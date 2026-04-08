package com.tianji.aigc.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.tianji.aigc.config.SessionProperties;
import com.tianji.aigc.domain.po.ChatSession;
import com.tianji.aigc.domain.vo.ChatSessionVO;
import com.tianji.aigc.domain.vo.MessageVO;
import com.tianji.aigc.domain.vo.SessionVO;
import com.tianji.aigc.mapper.ChatSessionMapper;
import com.tianji.aigc.memory.MyAssistantMessage;
import com.tianji.aigc.service.IChatSessionService;
import com.tianji.common.utils.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.tianji.aigc.constants.Constant.PROMPT_TEMPLATE;

/**
 * <p>
 * 对话session 服务实现类
 * </p>
 *
 * @author 东哥
 * @since 2026-03-17
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ChatSessionServiceImpl extends ServiceImpl<ChatSessionMapper, ChatSession> implements IChatSessionService {
    private final SessionProperties sessionProperties;
    private final ChatMemory chatMemory;
    private final ChatClient normalChatClient;


    /**
     * 1、创建会话（Day1 - 课堂1）
     *
     * @param num 热门问题数量
     * @return
     */
    @Override
    public SessionVO createSession(Integer num) {
        // 1、构建sessionVo
        SessionVO sessionVO = BeanUtil.toBean(sessionProperties,SessionVO.class);
        sessionVO.setSessionId(IdUtil.fastSimpleUUID());
        sessionVO.setExamples(RandomUtil.randomEleList(sessionProperties.getExamples(), num));

        // 2、新建会话信息
        ChatSession chatSession = ChatSession.builder()
                .sessionId(sessionVO.getSessionId())
                .userId(UserContext.getUser())
                .build();
        this.save(chatSession);
        return sessionVO;
    }

    /**
     * 2、换一换热门问题（Day1 - 课堂1）
     *
     * @param num 热门问题数量
     * @return
     */
    @Override
    public List<SessionVO.Example> hot(Integer num) {
        return RandomUtil.randomEleList(sessionProperties.getExamples(), num);
    }

    /**
     * 3、根据会话ID查询会话详情（Day2 - 课堂3）
     *
     * @param sessionId@return
     */
    @Override
    public List<MessageVO> getChatRecord(String sessionId) {
        List<Message> messages = chatMemory.get(sessionId, 100);
        return messages.stream()
                .map(message -> {
                    if (message instanceof MyAssistantMessage) {
                        return new MessageVO(message.getMessageType(),message.getText(),((MyAssistantMessage) message).getParams());
                    }
                    return MessageVO.builder().type(message.getMessageType()).content(message.getText()).build();
                })
                .toList();
    }

    /**
     * 4、异步更新会话标题（Day3 - 课堂1）
     *
     * @param sessionId
     * @param userId
     * @param question
     */
    @Async
    @Override
    public void asyncUpdateTitle(String sessionId, Long userId, String question) {
        // 1、查询会话
        ChatSession chatSession = this.lambdaQuery()
                .eq(ChatSession::getSessionId, sessionId)
                .eq(ChatSession::getUserId, userId)
                .one();

        // 2、如果会话为空，直接结束
        if(ObjectUtil.isEmpty(chatSession)){
            return;
        }

        // 3、如果原来的标题为空 且 新标题不为空，则更新标题
        if(ObjectUtil.isEmpty(chatSession.getTitle()) && ObjectUtil.isNotEmpty(question)){
            chatSession.setTitle(StrUtil.sub(question, 0, 100));
        }

        // 4、修改 更新时间
        chatSession.setUpdateTime(LocalDateTime.now());

        // 5、执行更新
        this.updateById(chatSession);
    }

    /**
     * 4、异步更新会话标题（Day3 - 课堂1）
     *
     * @param sessionId 会话ID
     * @param userId 用户ID
     * @param question 用户问题
     * @param answer 大模型回复
     */
    @Async
    @Override
    public void asyncUpdateTitle(String sessionId, Long userId, String question, String answer) {
        // 1、查询会话
        ChatSession chatSession = this.lambdaQuery()
                .eq(ChatSession::getSessionId, sessionId)
                .eq(ChatSession::getUserId, userId)
                .one();

        // 2、如果会话为空，直接结束
        if(ObjectUtil.isEmpty(chatSession)){
            return;
        }

        // 3、如果原来的标题为空
        if(ObjectUtil.isEmpty(chatSession.getTitle())){
            String prompt = StrUtil.format(PROMPT_TEMPLATE, question, answer);
            log.warn("提炼标题提示词：{}", prompt);

            // 4、调用大模型，帮我们提炼一个精炼的标题
            String title = normalChatClient.prompt(prompt).call().content();
            if(ObjectUtil.isNotEmpty(title)){
                chatSession.setTitle(title);
            }
        }

        // 4、修改 更新时间
        chatSession.setUpdateTime(LocalDateTime.now());

        // 5、执行更新
        this.updateById(chatSession);
    }

    /**
     * 5、查询历史会话列表（Day3 - 课堂2）
     *
     * @return
     */
    @Override
    public Map<String, List<ChatSessionVO>> queryHistorySessions() {
        // 1、查询历史会话列表
        // select * from chat_session where user_id = ? and title is not null order by update_time desc limit 30
        List<ChatSession> chatSessionList = this.lambdaQuery()
                .eq(ChatSession::getUserId, UserContext.getUser())
                .isNotNull(ChatSession::getTitle)
                .orderByDesc(ChatSession::getUpdateTime)
                .last(" limit 30")
                .list();

        // 2、将查询出来的会话列表转换为Vo列表
        //List<ChatSessionVO> list1 = chatSessionList.stream().map(chatSession -> BeanUtil.toBean(chatSession, ChatSessionVO.class)).toList();
        //List<ChatSessionVO> list2 = CollStreamUtil.toList(chatSessionList, chatSession -> BeanUtil.toBean(chatSession, ChatSessionVO.class));
        List<ChatSessionVO> chatSessionVOList = BeanUtil.copyToList(chatSessionList, ChatSessionVO.class);

        // 3、分组统计
        LocalDateTime now = LocalDateTime.now();
        Map<String, List<ChatSessionVO>> result = chatSessionVOList.stream().collect(Collectors.groupingBy(vo -> {
            long days = Math.abs(LocalDateTimeUtil.between(now, vo.getUpdateTime(), ChronoUnit.DAYS));
            if (days == 0) {
                return "当天";
            } else if (days <= 30) {
                return "最近30天";
            } else if (days <= 365) {
                return "最近1年";
            } else {
                return "1年以上";
            }
        }));

        return result;
    }

    /**
     * 6、删除历史会话列表（Day3 - 作业1）
     *
     * @param sessionId
     */
    @Override
    @Transactional
    public void deleteHistorySession(String sessionId) {
        // 1、删除数据库会话
        this.remove(Wrappers.<ChatSession>lambdaQuery().eq(ChatSession::getSessionId, sessionId));

        // 2、删除redis中的会话记忆
        chatMemory.clear(sessionId);
    }

    /**
     * 7、更新历史会话标题（Day3 - 作业2）
     *
     * @param sessionId
     * @param title
     */
    @Override
    public void updateTitle(String sessionId, String title) {
        this.lambdaUpdate()
                .eq(ChatSession::getSessionId, sessionId)
                .set(ChatSession::getTitle, StrUtil.sub(title, 0, 100))
                .update();
    }

    public static void main(String[] args) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime historyDateTime = LocalDateTime.of(2026, 3, 1, 0, 0, 0);
        long days = Math.abs(LocalDateTimeUtil.between(now, historyDateTime, ChronoUnit.DAYS));
        System.out.println("days = " + days);
    }
}
