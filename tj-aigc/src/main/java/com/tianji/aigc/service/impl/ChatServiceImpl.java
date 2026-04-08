package com.tianji.aigc.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.StrUtil;
import com.tianji.aigc.config.SystemPromptConfig;
import com.tianji.aigc.constants.Constant;
import com.tianji.aigc.domain.vo.ChatEventVO;
import com.tianji.aigc.service.IChatService;
import com.tianji.aigc.service.IChatSessionService;
import com.tianji.aigc.utils.ToolResultHolder;
import com.tianji.common.utils.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.tianji.aigc.constants.Constant.REQUEST_ID;
import static com.tianji.aigc.constants.Constant.USER_ID;
import static com.tianji.aigc.enums.ChatEventTypeEnum.*;
import static org.springframework.ai.chat.client.advisor.AbstractChatMemoryAdvisor.CHAT_MEMORY_CONVERSATION_ID_KEY;

/**
 * <p>
 * 对话session 服务实现类
 * </p>
 *
 * @author 东哥
 * @since 2026-03-17
 */
//@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements IChatService {
    private final ChatClient chatClient;
    private final SystemPromptConfig systemPromptConfig;
    private final static Map<String,Boolean> GENERATE_STATUS = new ConcurrentHashMap<>();  // 存放生成状态的Map（会话ID，是否继续生成）
    private final ChatMemory chatMemory;
    private final ChatEventVO STOP_EVENT = ChatEventVO.builder().eventType(STOP.getValue()).build();
    private final VectorStore vectorStore;
    private final IChatSessionService chatSessionService;

    /**
     * 3、流式聊天（Day1 - 课堂3）
     *
     * @param sessionId 会话ID
     * @param question  用户问题
     * @return
     */
    @Override
    public Flux<ChatEventVO> chat(String sessionId, String question) {
        // 1、大模型输出内容缓存器，用于输出中断前的数据存储（用于解决停止生成时，大模型内容未存储至会话记忆Bug）
        StringBuilder sessionRecord = new StringBuilder();

        // 2、生成请求ID，用于唯一标识本次请求，供后续课程Tool中的容器使用（Day2-课程卡片）
        String requestId = IdUtil.fastSimpleUUID();

        // 3、异步更新会话标题
        // new Thread(() -> chatSessionService.asyncUpdateTitle(sessionId,UserContext.getUser(),question)).start();
        // chatSessionService.asyncUpdateTitle(sessionId,UserContext.getUser(),question);

        // 4、发起流式聊天
        Flux<ChatEventVO> chatEventFlux = chatClient.prompt()
                .system(system -> system  // 设置系统提示词  -222-动态设置系统提示词
                        .text(systemPromptConfig.getChatSystemMessage().get())
                        .param("now", DateUtil.now())
                )
                .advisors(advisorSpec -> advisorSpec.param(CHAT_MEMORY_CONVERSATION_ID_KEY,sessionId))  // 用于会话记忆区分会话的
                .advisors(new QuestionAnswerAdvisor(vectorStore, SearchRequest.builder().query(question).topK(5).build()))  // 设置 RAG 的增强器
                .toolContext(Map.of(REQUEST_ID, requestId,USER_ID, UserContext.getUser()))  // 在tool的上下文中 设置请求ID参数（Day2-课程卡片）

                .user(question)  // 设置用户问题 -111-流式聊天基本功能
                .stream() // 发起流式聊天 -111-流式聊天基本功能
                .chatResponse() // 获取流式聊天的Flux结果 -111-流式聊天基本功能

                .doFirst(() -> GENERATE_STATUS.put(sessionId,true)) // 处理大模型返回数据流之前，存放打断标记为 true -333-打断输出
                .doOnComplete(() -> GENERATE_STATUS.remove(sessionId)) // 处理大模型返回数据流之后，移除打断标记 -333-打断输出
                .doOnError(throwable -> GENERATE_STATUS.remove(sessionId)) // 处理大模型返回数据流异常之后，移除打断标记 -333-打断输出
                .doOnCancel(() -> chatMemory.add(sessionId, new AssistantMessage(sessionRecord.toString())))

                .takeWhile(p -> GENERATE_STATUS.getOrDefault(sessionId,false)) // 筛选出打断标记为 false 的元素，如果为false终止输出 -333-打断输出
                .map(chatResponse -> {  // 对流式聊天结果元素做处理 -111-流式聊天基本功能
                    String text = chatResponse.getResult().getOutput().getText(); // 获取大模型返回的文本片段 -111-流式聊天基本功能
                    sessionRecord.append(text);

                    // 在大模型流式输出的最后一次，简历 消息ID messageId 与 请求ID requestId 的映射关系
                    String finishReason = chatResponse.getResult().getMetadata().getFinishReason();
                    if(StrUtil.equals(Constant.STOP,finishReason)){
                        String messageId = chatResponse.getMetadata().getId();
                        ToolResultHolder.put(messageId,REQUEST_ID, requestId);

                        // 异步更新会话标题
                        chatSessionService.asyncUpdateTitle(sessionId,UserContext.getUser(),question,sessionRecord.toString());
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
                            if(ObjectUtil.isNotEmpty(courseInfoMap)){
                                ChatEventVO chatEventVO = ChatEventVO.builder()  // 在大模型返回的流数据最后 追加结束标识（供前端关闭SSE长连接） -111-流式聊天基本功能
                                        .eventData(courseInfoMap)
                                        .eventType(PARAM.getValue())
                                        .build();
                                // 2、删除结果保持器中的数据
                                ToolResultHolder.remove(requestId);
                                return Flux.just(chatEventVO,STOP_EVENT); // 在大模型返回的流数据最后 追加结束标识（供前端关闭SSE长连接） -111-流式聊天基本功能

                            }
                            return Flux.just(STOP_EVENT);  // 在大模型返回的流数据最后 追加结束标识（供前端关闭SSE长连接） -111-流式聊天基本功能
                        })
                );
        return chatEventFlux;
    }

    /**
     * 4、打断聊天（Day1 - 课堂4）
     *
     * @param sessionId
     * @return
     */
    @Override
    public void stop(String sessionId) {
        // 1、移除当前会话在 Map中的标记
        GENERATE_STATUS.remove(sessionId);
    }
}
