package com.tianji.aigc.constants;

public interface Constant {
    String REQUEST_ID = "requestId";
    String USER_ID = "userId";
    String STOP = "STOP";

    String PROMPT_TEMPLATE = """
                    现有如下一轮与AI课程助手的对话，帮我侧重于用户提问，提炼出一个不超过15字的标题，将来用于区分用户对话，示例- 用户问题：早上好  AI回答：你好啊，我是你的智能课程助手，有什么需要帮助的吗？ 输出标题：早晨问候与日常交流。\
                    用户问题：{} AI回答：{}
                    """;

    interface Tools {
        String QUERY_COURSE_BY_ID = "根据课程id查询课程详细信息";
        String PRE_PLACE_ORDER = "购买课程预下单操作";
    }

    interface ToolParams {
        String COURSE_ID = "课程id";
        String COURSE_IDS = "课程id列表";
    }

}