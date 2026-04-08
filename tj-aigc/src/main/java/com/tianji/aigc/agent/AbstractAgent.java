package com.tianji.aigc.agent;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.tianji.aigc.constants.Constant;
import com.tianji.aigc.domain.vo.ChatEventVO;
import com.tianji.aigc.enums.AgentTypeEnum;
import com.tianji.aigc.service.IChatSessionService;
import com.tianji.aigc.utils.ToolResultHolder;
import com.tianji.common.utils.UserContext;
import org.jetbrains.annotations.NotNull;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.beans.factory.annotation.Autowired;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.tianji.aigc.constants.Constant.REQUEST_ID;
import static com.tianji.aigc.enums.ChatEventTypeEnum.*;
import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;

/**
 * @author Administrator
 * @version 1.0
 * @description: TODO
 * @date 2026/3/20 15:17
 */
public abstract class AbstractAgent {
    @Autowired
    private ChatClient chatClient;
    @Autowired
    private IChatSessionService chatSessionService;
    @Autowired
    private ChatMemory chatMemory;
    public final static Map<String,Boolean> GENERATE_STATUS = new ConcurrentHashMap<>();  // 存放生成状态的Map（会话ID，是否继续生成）
    public final static ChatEventVO STOP_EVENT = ChatEventVO.builder().eventType(STOP.getValue()).build();

    /**
     * 1、非流式聊天
     *
     * @param sessionId 会话ID
     * @param question  用户问题
     * @return
     */
    public String chat(String sessionId, String question) {
        // 1、发起非流式聊天
        String answer = getChatClientRequest(sessionId, question, null)
                .call()
                .content();

        // 2、异步更新会话标题
        chatSessionService.asyncUpdateTitle(sessionId,UserContext.getUser(),question,answer);
        return answer;
    }

    /**
     * 2、流式聊天
     *
     * @param sessionId 会话ID
     * @param question  用户问题
     * @return
     */
    public Flux<ChatEventVO> streamChat(String sessionId, String question) {
        // 1、大模型输出内容缓存器，用于输出中断前的数据存储（用于解决停止生成时，大模型内容未存储至会话记忆Bug）
        StringBuilder sessionRecord = new StringBuilder();

        // 2、生成请求ID，用于唯一标识本次请求，供后续课程Tool中的容器使用（Day2-课程卡片）
        String requestId = IdUtil.fastSimpleUUID();

        // 发起流式聊天
        Flux<ChatEventVO> chatEventFlux = getChatClientRequest(sessionId, question, requestId)
                .stream() // 发起流式聊天 -111-流式聊天基本功能
                .chatResponse() // 获取流式聊天的Flux结果 -111-流式聊天基本功能
                .doFirst(() -> GENERATE_STATUS.put(sessionId, true)) // 处理大模型返回数据流之前，存放打断标记为 true -333-打断输出
                .doOnComplete(() -> GENERATE_STATUS.remove(sessionId)) // 处理大模型返回数据流之后，移除打断标记 -333-打断输出
                .doOnError(throwable -> GENERATE_STATUS.remove(sessionId)) // 处理大模型返回数据流异常之后，移除打断标记 -333-打断输出
                .doOnCancel(() -> chatMemory.add(sessionId, new AssistantMessage(sessionRecord.toString())))

                .takeWhile(p -> GENERATE_STATUS.getOrDefault(sessionId, false)) // 筛选出打断标记为 false 的元素，如果为false终止输出 -333-打断输出
                .map(chatResponse -> {  // 对流式聊天结果元素做处理 -111-流式聊天基本功能
                    String text = chatResponse.getResult().getOutput().getText(); // 获取大模型返回的文本片段 -111-流式聊天基本功能
                    sessionRecord.append(text);

                    // 在大模型流式输出的最后一次，简历 消息ID messageId 与 请求ID requestId 的映射关系
                    String finishReason = chatResponse.getResult().getMetadata().getFinishReason();
                    if (StrUtil.equals(Constant.STOP, finishReason)) {
                        String messageId = chatResponse.getMetadata().getId();
                        ToolResultHolder.put(messageId, REQUEST_ID, requestId);

                        // 异步更新会话标题
                        chatSessionService.asyncUpdateTitle(sessionId, UserContext.getUser(), question, sessionRecord.toString());
                    }

                    return ChatEventVO.builder() // 封装 自定义的 eventVo -111-流式聊天基本功能
                            .eventData(text)
                            .eventType(DATA.getValue())
                            .build();
                })

                .concatWith(
                        Flux.defer(() -> {
                            // 1、通过会话请求ID从工具结果保持器中获取工具调用结果，如果不为空，将其追加至 结束标识之前
                            Map<String, Object> courseInfoMap = ToolResultHolder.get(requestId);
                            if (ObjectUtil.isNotEmpty(courseInfoMap)) {
                                ChatEventVO chatEventVO = ChatEventVO.builder()  // 在大模型返回的流数据最后 追加结束标识（供前端关闭SSE长连接） -111-流式聊天基本功能
                                        .eventData(courseInfoMap)
                                        .eventType(PARAM.getValue())
                                        .build();
                                // 2、删除结果保持器中的数据
                                ToolResultHolder.remove(requestId);
                                return Flux.just(chatEventVO, STOP_EVENT); // 在大模型返回的流数据最后 追加结束标识（供前端关闭SSE长连接） -111-流式聊天基本功能

                            }
                            return Flux.just(STOP_EVENT);  // 在大模型返回的流数据最后 追加结束标识（供前端关闭SSE长连接） -111-流式聊天基本功能
                        })
                );
        return chatEventFlux;
    }

    @NotNull
    private ChatClient.ChatClientRequestSpec getChatClientRequest(String sessionId, String question,String requestId) {
        return chatClient.prompt()
                .system(system -> system  // 设置系统提示词  -222-动态设置系统提示词
                        .text(this.systemMessage())  // systemPromptConfig.getChatSystemMessage().get()
                        .params(this.systemMessageParams())  // "now", DateUtil.now()
                )

                .advisors(this.advisors(question))  // 设置 RAG 的增强器  // new QuestionAnswerAdvisor(vectorStore, SearchRequest.builder().query(question).topK(5).build())
                .advisors(advisorSpec -> advisorSpec.params(this.advisorParams(sessionId)))  // 用于会话记忆区分会话的  // advisorSpec -> advisorSpec.param(CHAT_MEMORY_CONVERSATION_ID_KEY,sessionId)

                .tools(this.tools())
                .toolContext(this.toolContext(requestId))  // 在tool的上下文中 设置请求ID参数（Day2-课程卡片）  // Map.of(REQUEST_ID, requestId,USER_ID, UserContext.getUser())
                .user(question);
    }

    /**
     * 3、设置智能体的 系统提示词
     * @return
     */
    public String systemMessage() {
        return "";
    }

    /**
     * 4、设置智能体的 系统提示词参数
     * @return
     */
    public Map<String, Object> systemMessageParams() {
        return Map.of();
    }

    /**
     * 5、设置智能体的 增强器
     * @return
     */
    public List<Advisor> advisors(String question) {
        return List.of();
    }

    /**
     * 6、设置智能体的 增强器参数
     * @return
     */
    public Map<String, Object> advisorParams(String sessionId) {
        return Map.of(CHAT_MEMORY_CONVERSATION_ID_KEY,sessionId);
    }

    /**
     * 7、设置智能体的 工具
     * @return
     */
    public Object[] tools() {
        return new Object[]{};
    }

    /**
     * 8、设置智能体的 工具参数
     * @return
     */
    public Map<String, Object> toolContext(String requestId) {
        return Map.of();
    }

    public abstract AgentTypeEnum getAgentType();
}
