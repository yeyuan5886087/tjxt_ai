package com.tianji.aigc.service;

import com.tianji.aigc.domain.po.ChatSession;
import com.baomidou.mybatisplus.extension.service.IService;
import com.tianji.aigc.domain.vo.ChatSessionVO;
import com.tianji.aigc.domain.vo.MessageVO;
import com.tianji.aigc.domain.vo.SessionVO;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 对话session 服务类
 * </p>
 *
 * @author 东哥
 * @since 2026-03-17
 */
public interface IChatSessionService extends IService<ChatSession> {
    /**
     * 1、创建会话（Day1 - 课堂1）
     * @param num 热门问题数量
     * @return
     */
    SessionVO createSession(Integer num);

    /**
     * 2、换一换热门问题（Day1 - 课堂1）
     * @param num 热门问题数量
     * @return
     */
    List<SessionVO.Example> hot(Integer num);

    /**
     * 3、根据会话ID查询会话详情（Day2 - 课堂3）
     * @param num 热门问题数量
     * @return
     */
    List<MessageVO> getChatRecord(String sessionId);

    /**
     * 4、异步更新会话标题（Day3 - 课堂1）
     * @param sessionId 会话ID
     * @param userId 用户ID
     * @param question 用户问题
     */
    void asyncUpdateTitle(String sessionId, Long userId, String question);


    /**
     * 4、异步更新会话标题（Day3 - 课堂1）
     *
     * @param sessionId 会话ID
     * @param userId 用户ID
     * @param question 用户问题
     * @param answer 大模型回复
     */
    void asyncUpdateTitle(String sessionId, Long userId, String question,String answer);

    /**
     * 5、查询历史会话列表（Day3 - 课堂2）
     * @return
     */
    Map<String, List<ChatSessionVO>> queryHistorySessions();

    /**
     * 6、删除历史会话列表（Day3 - 作业1）
     */
    void deleteHistorySession(String sessionId);

    /**
     * 7、更新历史会话标题（Day3 - 作业2）
     */
    void updateTitle(String sessionId, String title);
}
