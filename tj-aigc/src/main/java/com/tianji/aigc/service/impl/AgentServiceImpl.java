package com.tianji.aigc.service.impl;

import cn.hutool.core.util.ObjectUtil;
import cn.hutool.extra.spring.SpringUtil;
import com.tianji.aigc.agent.AbstractAgent;
import com.tianji.aigc.agent.impl.RouteAgent;
import com.tianji.aigc.domain.vo.ChatEventVO;
import com.tianji.aigc.enums.AgentTypeEnum;
import com.tianji.aigc.service.IChatService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.EnumMap;
import java.util.Map;

import static com.tianji.aigc.agent.AbstractAgent.GENERATE_STATUS;
import static com.tianji.aigc.agent.AbstractAgent.STOP_EVENT;
import static com.tianji.aigc.enums.ChatEventTypeEnum.DATA;

/**
 * <p>
 * 对话session 服务实现类
 * </p>
 *
 * @author 东哥
 * @since 2026-03-17
 */
@Service
@RequiredArgsConstructor
public class AgentServiceImpl implements IChatService {
    private final RouteAgent routeAgent;
    private final Map<AgentTypeEnum, AbstractAgent> AGENT_MAP = new EnumMap<>(AgentTypeEnum.class);
    private final SpringUtil springUtil;

    @PostConstruct
    public void init(){
        Map<String, AbstractAgent> beansOfType = SpringUtil.getBeansOfType(AbstractAgent.class);
        beansOfType.values().forEach(agent -> AGENT_MAP.put(agent.getAgentType(),agent));
        System.out.println("beansOfType = " + beansOfType);
    }


    /**
     * 1、流式聊天
     *
     * @param sessionId 会话ID
     * @param question  用户问题
     * @return
     */
    @Override
    public Flux<ChatEventVO> chat(String sessionId, String question) {
        // 1、调用路由智能体，推测用户的意图（返回一个单词）
        String result = routeAgent.chat(sessionId, question);

        // 2、根据返回的用户意图标识，去选择对应的 智能体
        AgentTypeEnum agentTypeEnum = AgentTypeEnum.agentNameOf(result);
        AbstractAgent nextAgent = AGENT_MAP.get(agentTypeEnum);

        // 3、如果选择的智能体为空，直接返回路由智能体的自然语言结果即可
        if (ObjectUtil.isNull(nextAgent)) {
            ChatEventVO dataEvent = ChatEventVO.builder() // 封装 自定义的 eventVo -111-流式聊天基本功能
                    .eventData(result)
                    .eventType(DATA.getValue())
                    .build();
            return Flux.just(dataEvent, STOP_EVENT);
        }

        // 4、如果选择的智能体不为空，用选择的智能体进一步处理用户的问题
        return nextAgent.streamChat(sessionId, question);
    }

    /**
     * 2、打断聊天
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
