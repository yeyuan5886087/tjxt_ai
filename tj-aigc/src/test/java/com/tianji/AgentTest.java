package com.tianji;

import com.tianji.aigc.agent.impl.*;
import com.tianji.aigc.domain.vo.ChatEventVO;
import com.tianji.common.utils.UserContext;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import reactor.core.publisher.Flux;

/**
 * @author Administrator
 * @version 1.0
 * @description: TODO
 * @date 2026/3/20 16:29
 */
@SpringBootTest
public class AgentTest {
    @Autowired
    private RouteAgent routeAgent;

    @Resource
    private RecommendAgent recommendAgent;

    @Resource
    private BuyAgent buyAgent;

    @Resource
    private ConsultAgent consultAgent;

    @Resource
    private KnowledgeAgent knowledgeAgent;

    @Test
    public void processStream() throws InterruptedException {
        String question = "简要说明，java什么";
        String sessionId = "123";
        UserContext.setUser(2L);
        Flux<ChatEventVO> flux = knowledgeAgent.streamChat(sessionId,question);
        flux.subscribe(System.out::println);

        // 阻塞主线程，防止主线程结束，子线程终止
        Thread.sleep(100000);
    }

    @Test
    public void testConsultAgent() throws InterruptedException {
        String question = "课程多少钱，课程id为：1589905661084430337";
        String sessionId = "123";
        UserContext.setUser(2L);
        Flux<ChatEventVO> flux = consultAgent.streamChat(sessionId,question);
        flux.subscribe(System.out::println);

        // 阻塞主线程，防止主线程结束，子线程终止
        Thread.sleep(100000);
    }

    @Test
    public void testBuyAgent() throws InterruptedException {
        String question = "下单购买，课程id为：1589905661084430337";
        String sessionId = "123";
        UserContext.setUser(2L);
        Flux<ChatEventVO> flux = buyAgent.streamChat(sessionId, question);
        flux.subscribe(System.out::println);

        // 阻塞主线程，防止主线程结束，子线程终止
        Thread.sleep(100000);
    }

    @Test
    public void testRecommendAgent() throws InterruptedException {
        String question = "推荐课程，20岁，本科，对产品运营感兴趣";
        String sessionId = "123";
        UserContext.setUser(2L);
        Flux<ChatEventVO> flux = recommendAgent.streamChat(sessionId, question);
        flux.subscribe(System.out::println);

        // 阻塞主线程，防止主线程结束，子线程终止
        Thread.sleep(100000);
    }
    @Test
    void testRouteAgent() {
        // Assert.equals(this.routeAgent.chat("最新有哪些课程", "1"), AgentTypeEnum.RECOMMEND.getAgentName());
        // Assert.equals(this.routeAgent.chat("下单购买这个课程", "1"), AgentTypeEnum.BUY.getAgentName());
        // Assert.equals(this.routeAgent.chat("这个课程是多少钱", "1"), AgentTypeEnum.CONSULT.getAgentName());
        // Assert.equals(this.routeAgent.chat("java是什么", "1"), AgentTypeEnum.KNOWLEDGE.getAgentName());
        System.out.println(this.routeAgent.chat("1", "最新有哪些课程"));
        System.out.println(this.routeAgent.chat("1", "下单购买这个课程"));
        System.out.println(this.routeAgent.chat("1", "这个课程是多少钱"));
        System.out.println(this.routeAgent.chat("1", "java是什么"));
    }
}
