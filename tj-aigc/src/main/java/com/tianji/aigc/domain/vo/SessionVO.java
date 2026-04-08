package com.tianji.aigc.domain.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "创建会话结果VO")
public class SessionVO {

    /**
     * 会话ID，用于唯一标识当前的AI助手会话。
     */
    @Schema(description = "会话ID")
    private String sessionId;

    /**
     * AI助手的标题，用于显示助手的名称或身份。
     */
    @Schema(description = "AI助手的标题")
    private String title;

    /**
     * AI助手的描述，简要介绍助手的功能或特点。
     */
    @Schema(description = "AI助手的描述")
    private String describe;

    /**
     * 示例列表，包含一些使用助手的示例。
     */
    @Schema(description = "热门问题列表")
    private List<Example> examples;

    /**
     * Example类表示每个示例的标题和描述。
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Example {

        /**
         * 示例的标题，描述了示例的类型或内容。
         */
        @Schema(description = "热门问题标题")
        private String title;

        /**
         * 示例的描述，具体说明了示例的内容或问题。
         */
        @Schema(description = "热门问题描述")
        private String describe;
    }

}
