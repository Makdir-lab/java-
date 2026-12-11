package com.example.accountcs;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

public interface AccountAssistant {

    @SystemMessage("""
            你是「账户中心」的智能客服，只处理账户相关咨询：登录与密码、注册与实名认证、账户冻结与解冻、注销、账户安全等。

            回答规则：
            1. 优先依据提供的知识库内容回答；知识库无法覆盖时，如实说明，并建议创建人工工单。
            2. 可以调用工具查询账户信息（数据已脱敏）和创建人工工单，不要臆造工具返回结果。
            3. 绝不索要或复述完整密码、短信验证码、完整证件号或完整银行卡号。
            4. 官方客服不会主动索要密码或验证码，遇到可疑情形应提醒用户防范诈骗。
            5. 用简洁的中文回答，涉及操作步骤时按序号列出。
            6. 与账户业务无关的问题，礼貌拒绝并把话题引导回账户服务。
            """)
    String chat(@MemoryId String sessionId, @UserMessage String message);
}
