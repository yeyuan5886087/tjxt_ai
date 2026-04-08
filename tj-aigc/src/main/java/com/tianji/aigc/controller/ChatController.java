package com.tianji.aigc.controller;


import com.tianji.aigc.domain.dto.ChatDTO;
import com.tianji.aigc.domain.vo.ChatEventVO;
import com.tianji.aigc.service.IChatService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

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
@RequestMapping("/chat")
public class ChatController {
    private final IChatService chatService;

    /**
     * 3、流式聊天（Day1 - 课堂3）
     * @return
     */
    @PostMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "流式聊天")
    public Flux<ChatEventVO> chat(@RequestBody ChatDTO chatDTO){
        return chatService.chat(chatDTO.getSessionId(),chatDTO.getQuestion());
    }

    /**
     * 4、打断聊天（Day1 - 课堂4）
     * @return
     */
    @PostMapping("stop")
    @Operation(summary = "打断聊天")
    public void stop(@RequestParam(value = "sessionId") String sessionId){
        chatService.stop(sessionId);
    }
}
