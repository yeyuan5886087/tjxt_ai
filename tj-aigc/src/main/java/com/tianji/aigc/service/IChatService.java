package com.tianji.aigc.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.tianji.aigc.domain.po.ChatSession;
import com.tianji.aigc.domain.vo.ChatEventVO;
import com.tianji.aigc.domain.vo.SessionVO;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * <p>
 * 对话session 服务类
 * </p>
 *
 * @author 东哥
 * @since 2026-03-17
 */
public interface IChatService {
    /**
     * 3、流式聊天（Day1 - 课堂3）
     * @param sessionId 会话ID
     * @param question 用户问题
     * @return
     */
    Flux<ChatEventVO> chat(String sessionId, String question);

    /**
     * 4、打断聊天（Day1 - 课堂4）
     * @return
     */
    void stop(String sessionId);
}
