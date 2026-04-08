package com.tianji.aigc.controller;


import com.tianji.aigc.domain.vo.ChatSessionVO;
import com.tianji.aigc.domain.vo.MessageVO;
import com.tianji.aigc.domain.vo.SessionVO;
import com.tianji.aigc.service.IChatSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 对话session 前端控制器
 * </p>
 *
 * @author 东哥
 * @since 2026-03-17
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/session")
@Tag(name = "会话session相关接口")
public class ChatSessionController {
    private final IChatSessionService sessionService;

    /**
     * 1、创建会话（Day1 - 课堂1）
     * @param num 热门问题数量
     * @return
     */
    @PostMapping
    @Operation(summary = "创建会话")
    public SessionVO createSession(
            @Parameter(description = "热门问题数量")
            @RequestParam(value = "n",defaultValue = "3") Integer num){
        return sessionService.createSession(num);
    }

    /**
     * 2、换一换热门问题（Day1 - 课堂2）
     * @param num 热门问题数量
     * @return
     */
    @GetMapping("hot")
    @Operation(summary = "换一换热门问题")
    public List<SessionVO.Example> hot(
            @Parameter(description = "热门问题数量")
            @RequestParam(value = "n",defaultValue = "3") Integer num){
        return sessionService.hot(num);
    }

    /**
     * 3、根据会话ID查询会话详情（Day2 - 课堂3）
     * @param num 热门问题数量
     * @return
     */
    @GetMapping("{sessionId}")
    @Operation(summary = "根据会话ID查询会话详情")
    public List<MessageVO> getChatRecord(
            @Parameter(description = "热门问题数量")
            @PathVariable("sessionId") String sessionId){
        return sessionService.getChatRecord(sessionId);
    }

    /**
     * 4、查询历史会话列表（Day3 - 课堂2）
     * @return
     */
    @GetMapping("history")
    @Operation(summary = "查询历史会话列表")
    public Map<String,List<ChatSessionVO>> queryHistorySessions(){
        return sessionService.queryHistorySessions();
    }

    /**
     * 5、删除历史会话列表（Day3 - 作业1）
     */
    @DeleteMapping("/history")
    public void deleteHistorySession(@RequestParam("sessionId") String sessionId) {
        this.sessionService.deleteHistorySession(sessionId);
    }

    /**
     * 6、更新历史会话标题（Day3 - 作业2）
     */
    @PutMapping("/history")
    public void updateTitle(@RequestParam("sessionId") String sessionId,
                            @RequestParam("title") String title) {
        this.sessionService.updateTitle(sessionId, title);
    }
}
