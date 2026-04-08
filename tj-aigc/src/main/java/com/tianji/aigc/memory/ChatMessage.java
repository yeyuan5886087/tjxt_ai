package com.tianji.aigc.memory;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.json.JSONUtil;
import com.tianji.aigc.utils.ToolResultHolder;
import lombok.Data;
import org.springframework.ai.chat.messages.*;
import org.springframework.ai.model.Media;

import java.util.List;
import java.util.Map;

import static com.tianji.aigc.constants.Constant.REQUEST_ID;

@Data
public class ChatMessage {
    private MessageType messageType;
    private Map<String, Object> metadata = Map.of();
    private List<Media> media = List.of();
    private List<AssistantMessage.ToolCall> toolCalls = List.of();
    private String textContent;

    private List<ToolResponseMessage.ToolResponse> toolResponses = List.of();
    private Map<String, Object> params = Map.of();  // 课程卡片

    /**
     * 将Message对象转换为Redis存储格式的JSON字符串
     *
     * @param message 需要转换的原始消息对象
     * @return 符合Redis存储规范的JSON字符串
     */
    public static String toJson(Message message) {
        var chatMessage = BeanUtil.toBean(message, ChatMessage.class);
        // 设置消息内容
        chatMessage.setTextContent(message.getText());
        if (message instanceof AssistantMessage assistantMessage) {
            chatMessage.setToolCalls(assistantMessage.getToolCalls());

            // Day2 -Bug解决：解决卡片json未保存至会话记忆问题
            // 课程卡片已经存储在了 结果保持器 中，所以拿出来就可以了，存储到 ChatMessage 中的 param参数即可
            String messageId = Convert.toStr(message.getMetadata().get("id"));
            String requestId = Convert.toStr(ToolResultHolder.get(messageId, REQUEST_ID));
            Map<String, Object> params = ToolResultHolder.get(requestId);
            if(ObjectUtil.isNotEmpty(params)){
                chatMessage.setParams(params);
            }
            ToolResultHolder.remove(messageId);
        }

        if (message instanceof ToolResponseMessage toolResponseMessage) {
            chatMessage.setToolResponses(toolResponseMessage.getResponses());
        }
        return JSONUtil.toJsonStr(chatMessage);
    }

    /**
     * 将Redis存储的JSON字符串反序列化为对应的Message对象
     *
     * @param json Redis存储的JSON格式消息数据
     * @return 对应类型的Message对象
     * @throws RuntimeException 当无法识别的消息类型时抛出异常
     */
    public static Message toMessage(String json) {
        var chatMessage = JSONUtil.toBean(json, ChatMessage.class);
        switch (chatMessage.getMessageType()) {
            case SYSTEM -> {
                return new SystemMessage(chatMessage.getTextContent());
            }
            case USER -> {
                return new UserMessage(chatMessage.getTextContent(), chatMessage.getMedia(), chatMessage.getMetadata());
            }
            case ASSISTANT -> {
                // return new AssistantMessage(chatMessage.getTextContent(), chatMessage.getMetadata(), chatMessage.getToolCalls(), chatMessage.getMedia());
                return new MyAssistantMessage(chatMessage.getTextContent(), chatMessage.getMetadata(), chatMessage.getToolCalls(), chatMessage.getMedia(), chatMessage.getParams());
            }
            case TOOL -> {
                return new ToolResponseMessage(chatMessage.getToolResponses(), chatMessage.getMetadata());
            }
        }

        throw new RuntimeException("Message data conversion failed.");
    }

}