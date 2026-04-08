package com.tianji.aigc.agent.impl;

import com.tianji.aigc.agent.AbstractAgent;
import com.tianji.aigc.config.SystemPromptConfig;
import com.tianji.aigc.enums.AgentTypeEnum;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * @author Administrator
 * @version 1.0
 * @description: TODO
 * @date 2026/3/20 16:17
 */
@Component
public class KnowledgeAgent extends AbstractAgent {
    @Autowired
    private SystemPromptConfig systemPromptConfig;

    /**
     * 3、设置智能体的 系统提示词
     *
     * @return
     */
    @Override
    public String systemMessage() {
        return systemPromptConfig.getKnowledgeAgentSystemMessage().get();
    }

    @Override
    public AgentTypeEnum getAgentType() {
        return AgentTypeEnum.KNOWLEDGE;
    }
}
