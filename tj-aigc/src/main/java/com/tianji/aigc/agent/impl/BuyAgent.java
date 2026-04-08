package com.tianji.aigc.agent.impl;

import com.tianji.aigc.agent.AbstractAgent;
import com.tianji.aigc.config.SystemPromptConfig;
import com.tianji.aigc.enums.AgentTypeEnum;
import com.tianji.aigc.tools.CourseTool;
import com.tianji.aigc.tools.OrderTools;
import com.tianji.common.utils.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

import static com.tianji.aigc.constants.Constant.REQUEST_ID;
import static com.tianji.aigc.constants.Constant.USER_ID;

/**
 * @author Administrator
 * @version 1.0
 * @description: TODO
 * @date 2026/3/20 16:17
 */
@Component
@RequiredArgsConstructor
public class BuyAgent extends AbstractAgent {
    private final SystemPromptConfig systemPromptConfig;
    private final VectorStore vectorStore;
    private final OrderTools orderTools;

    /**
     * 3、设置智能体的 系统提示词
     *
     * @return
     */
    @Override
    public String systemMessage() {
        return systemPromptConfig.getBuyAgentSystemMessage().get();
    }

    /**
     * 7、设置智能体的 工具
     *
     * @return
     */
    @Override
    public Object[] tools() {
        return new Object[]{orderTools};
    }

    /**
     * 8、设置智能体的 工具参数
     *
     * @param requestId
     * @return
     */
    @Override
    public Map<String, Object> toolContext(String requestId) {
        return Map.of(REQUEST_ID, requestId, USER_ID, UserContext.getUser());
    }

    @Override
    public AgentTypeEnum getAgentType() {
        return AgentTypeEnum.BUY;
    }
}
