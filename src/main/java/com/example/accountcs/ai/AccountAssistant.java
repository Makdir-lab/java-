package com.example.accountcs.ai;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

/**
 * 账户智能客服的 AiServices 接口。
 *
 * <p>由 {@link AssistantFactory} 构建为运行时实现，具备以下能力：</p>
 * <ul>
 *   <li>系统提示词约束业务范围与安全规则；</li>
 *   <li>RAG：每轮对话自动检索知识库并注入上下文；</li>
 *   <li>工具调用：{@link AccountTools} 中的账户查询与工单创建；</li>
 *   <li>会话记忆：按会话 ID 隔离的多轮对话窗口。</li>
 * </ul>
 */
public interface AccountAssistant {

    /**
     * 处理一轮用户咨询。
     *
     * @param sessionId 会话标识，相同标识共享多轮对话记忆
     * @param message   用户问题原文
     * @return 助手回答
     */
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
