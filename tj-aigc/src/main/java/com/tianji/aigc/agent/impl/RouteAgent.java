package com.tianji.aigc.agent.impl;

import com.tianji.aigc.advisor.RecordOptimizationAdvisor;
import com.tianji.aigc.agent.AbstractAgent;
import com.tianji.aigc.config.SystemPromptConfig;
import com.tianji.aigc.enums.AgentTypeEnum;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @author Administrator
 * @version 1.0
 * @description: TODO
 * @date 2026/3/20 16:17
 */
@Component
public class RouteAgent extends AbstractAgent {
    @Autowired
    private SystemPromptConfig systemPromptConfig;
    @Autowired
    private Advisor recordOptimizationAdvisor;

    /**
     * 3、设置智能体的 系统提示词
     *
     * @return
     */
    @Override
    public String systemMessage() {
        return systemPromptConfig.getRouteAgentSystemMessage().get();
    }

    /**
     * 5、设置智能体的 增强器
     *
     * @param question
     * @return
     */
    @Override
    public List<Advisor> advisors(String question) {
        return List.of(recordOptimizationAdvisor);
    }

    @Override
    public AgentTypeEnum getAgentType() {
        return AgentTypeEnum.ROUTE;
    }
}
