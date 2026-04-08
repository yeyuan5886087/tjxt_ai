package com.tianji.aigc.config;

import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.tianji.aigc.advisor.RecordOptimizationAdvisor;
import com.tianji.aigc.memory.RedisChatMemory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @author Administrator
 * @version 1.0
 * @description: TODO
 * @date 2026/3/17 16:09
 */
@Configuration
public class SpringAIConfig {
    @Bean
    public ChatMemory chatMemory(){
        return new RedisChatMemory();
    }

   /* @Bean
    public ChatClient chatClient(DashScopeChatModel dashScopeChatModel,
                                 ChatMemory chatMemory,
                                 CourseTool courseTool,
                                 OrderTools orderTools){
        return ChatClient.builder(dashScopeChatModel)
                .defaultAdvisors(
                        new SimpleLoggerAdvisor(), // 日志增强器
                        new MessageChatMemoryAdvisor(chatMemory) // 会话记忆增强器
                )
                .defaultTools(
                        courseTool, // 注册课程工具
                        orderTools // 注册订单工具
                )
                .build();
    }*/

    @Bean
    public ChatClient normalChatClient(DashScopeChatModel dashScopeChatModel){
        return ChatClient.builder(dashScopeChatModel).build();
    }

     @Bean
    public ChatClient chatClient(DashScopeChatModel dashScopeChatModel,
                                 ChatMemory chatMemory){
        return ChatClient.builder(dashScopeChatModel)
                .defaultAdvisors(
                        new SimpleLoggerAdvisor(), // 日志增强器
                        new MessageChatMemoryAdvisor(chatMemory) // 会话记忆增强器
                )
                .build();
    }

/*    @Bean
    public Advisor recordOptimizationAdvisor(RedisChatMemory redisChatMemory){
        return new RecordOptimizationAdvisor(redisChatMemory);
    }*/

}
