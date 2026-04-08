package com.tianji.aigc.agent.impl;

import cn.hutool.core.date.DateUtil;
import com.tianji.aigc.agent.AbstractAgent;
import com.tianji.aigc.config.SystemPromptConfig;
import com.tianji.aigc.enums.AgentTypeEnum;
import com.tianji.aigc.tools.CourseTool;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.client.advisor.QuestionAnswerAdvisor;
import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

import static com.tianji.aigc.constants.Constant.REQUEST_ID;

/**
 * @author Administrator
 * @version 1.0
 * @description: TODO
 * @date 2026/3/20 16:17
 */
@Component
@RequiredArgsConstructor
public class ConsultAgent extends AbstractAgent {
    private final SystemPromptConfig systemPromptConfig;
    private final VectorStore vectorStore;
    private final CourseTool courseTool;

    /**
     * 3、设置智能体的 系统提示词
     *
     * @return
     */
    @Override
    public String systemMessage() {
        return systemPromptConfig.getConsultAgentSystemMessage().get();
    }

    /**
     * 4、设置智能体的 系统提示词参数
     *
     * @return
     */
    @Override
    public Map<String, Object> systemMessageParams() {
        return Map.of("now", DateUtil.now());
    }

    /**
     * 5、设置智能体的 增强器
     *
     * @param question
     * @return
     */
    @Override
    public List<Advisor> advisors(String question) {
        return List.of(new QuestionAnswerAdvisor(vectorStore, SearchRequest.builder().query(question).topK(5).build()));
    }

    /**
     * 7、设置智能体的 工具
     *
     * @return
     */
    @Override
    public Object[] tools() {
        return new Object[]{courseTool};
    }

    /**
     * 8、设置智能体的 工具参数
     *
     * @param requestId
     * @return
     */
    @Override
    public Map<String, Object> toolContext(String requestId) {
        return Map.of(REQUEST_ID, requestId);
    }

    @Override
    public AgentTypeEnum getAgentType() {
        return AgentTypeEnum.CONSULT;
    }
}
