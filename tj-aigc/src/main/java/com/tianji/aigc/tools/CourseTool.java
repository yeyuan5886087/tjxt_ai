package com.tianji.aigc.tools;

import cn.hutool.core.convert.Convert;
import com.tianji.aigc.tools.result.CourseInfo;
import com.tianji.api.client.course.CourseClient;
import com.tianji.aigc.utils.ToolResultHolder;
import lombok.RequiredArgsConstructor;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.util.Optional;

import static com.tianji.aigc.constants.Constant.REQUEST_ID;
import static com.tianji.aigc.constants.Constant.ToolParams.COURSE_ID;
import static com.tianji.aigc.constants.Constant.Tools.QUERY_COURSE_BY_ID;

/**
 * @author Administrator
 * @version 1.0
 * @description: TODO
 * @date 2026/3/19 11:02
 */
@Component
@RequiredArgsConstructor
public class CourseTool {
    private final CourseClient courseClient;

    /**
     * 1、根据课程ID查询课程详情（Day2-课堂1）
     * @param courseId
     * @return
     */
    @Tool(description = QUERY_COURSE_BY_ID)
    public CourseInfo queryCourseById(@ToolParam(description = COURSE_ID) Long courseId,
                                      ToolContext toolContext){


        /*// 1、校验courseId是否为空
        if(ObjectUtil.isNull(courseId)){
            return null;
        }

        // 2、根据ID查询课程详情
        CourseBaseInfoDTO courseBaseInfoDTO = courseClient.baseInfo(courseId, true);
        return CourseInfo.of(courseBaseInfoDTO);*/

        return Optional.ofNullable(courseId)
                .map(id -> CourseInfo.of(courseClient.baseInfo(courseId, true)))  // 远程调用查询课程基本信息
                .map(courseInfo -> {
                    String requestId = Convert.toStr(toolContext.getContext().get(REQUEST_ID));  // 获取请求ID
                    ToolResultHolder.put(requestId,"courseInfo_" + courseId, courseInfo); // 将工具调用结果存储在结果保持器中  会话请求ID： 课程ID ： 课程详情对象
                    return courseInfo;
                })
                .orElse(null);
    }
}
