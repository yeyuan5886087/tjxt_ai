package com.tianji.aigc.memory;

import cn.hutool.core.collection.CollStreamUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.json.JSONUtil;
import com.tianji.common.utils.UserContext;
import lombok.NoArgsConstructor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;

/**
 * @author Administrator
 * @version 1.0
 * @description: TODO
 * @date 2026/3/17 18:03
 */
@NoArgsConstructor
public class RedisChatMemory implements ChatMemory {
    private String prefix = "CHAT:";
    @Autowired
    private StringRedisTemplate redisTemplate;

    public RedisChatMemory(String prefix) {
        this.prefix = prefix;
    }

    /**
     * 1、添加会话记忆
     * @param conversationId 会话ID
     * @param messages 消息集合
     */
    @Override
    public void add(String conversationId, List<Message> messages) {
        // 1、判断消息集合是否为空，为空直接结束
        if(ObjectUtil.isEmpty(messages)){
            return;
        }

        // 2、获取key
        String key = this.getKey(conversationId);

        // 3、向Redis List结构存储会话记忆
        //redisTemplate.opsForList().rightPushAll(key, messages.stream().map(message -> JSONUtil.toJsonStr(message)).toList());
        //redisTemplate.opsForList().rightPushAll(key, CollStreamUtil.toList(messages, JSONUtil::toJsonStr));

        redisTemplate.opsForList().rightPushAll(key, CollStreamUtil.toList(messages,ChatMessage::toJson));
    }


    /**
     * 2、根据会话ID查询会话记忆
     * @param conversationId
     * @param lastN
     * @return
     */
    @Override
    public List<Message> get(String conversationId, int lastN) {
        // 1、判断消息条数合理性
        if(lastN <= 0){
            return List.of();
        }

        // 2、获取key
        String key = this.getKey(conversationId);

        // 3、获取会话记忆
        int index = -1;
        if(lastN != 100){
            index = lastN;
        }
        List<String> chatMemoryJsonList  = redisTemplate.opsForList().range(key, 0, index);
        if(ObjectUtil.isEmpty(chatMemoryJsonList)){
            return List.of();
        }
        //List<Message> chatMemoryList = CollStreamUtil.toList(chatMemoryJsonList, json -> JSONUtil.toBean(json, Message.class));

        List<Message> chatMemoryList = CollStreamUtil.toList(chatMemoryJsonList, ChatMessage::toMessage);
        return chatMemoryList;
    }

    /**
     * 3、根据会话ID删除会话记忆
     * @param conversationId
     */
    @Override
    public void clear(String conversationId) {
        redisTemplate.delete(this.getKey(conversationId));
    }

    private String getKey(String conversationId) {
        return prefix + UserContext.getUser() + ":" + conversationId;
    }

    /**
     * 4、根据会话ID删除 最后两条会话记忆
     * @param conversationId
     */
    public void optimization(String conversationId) {
        String key = getKey(conversationId);
        this.redisTemplate.opsForList().rightPop(key,2);

    }
}
