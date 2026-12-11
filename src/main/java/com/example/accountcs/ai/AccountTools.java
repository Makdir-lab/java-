package com.example.accountcs.ai;

import dev.langchain4j.agent.tool.Tool;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 供大模型调用的业务工具集（演示数据）。
 *
 * <p>工具方法由 LangChain4j 按 {@link Tool} 的注解描述暴露给大模型，
 * 返回值会回传给大模型参与回答生成。所有数据均为虚构，姓名与手机号已脱敏；
 * 生产环境应替换为真实账户服务，并按最小必要原则裁剪返回字段。</p>
 */
public class AccountTools {

    /** 演示账户数据（账号 ID → 账户信息）。 */
    private static final Map<String, Account> ACCOUNTS = Map.of(
            "A1001", new Account("张*华", "正常", "黄金会员", "138****1234"),
            "A1002", new Account("李*", "冻结", "普通会员", "139****8888")
    );

    /** 工单号起始序号，创建后从 5001 开始递增。 */
    private static final int TICKET_SEQUENCE_START = 5000;

    private final AtomicInteger ticketSequence = new AtomicInteger(TICKET_SEQUENCE_START);

    /**
     * 账户信息（已脱敏）。
     *
     * @param maskedName  脱敏姓名
     * @param status      账户状态
     * @param level       会员等级
     * @param maskedPhone 脱敏手机号
     */
    private record Account(String maskedName, String status, String level, String maskedPhone) {
    }

    /**
     * 根据账号 ID 查询账户基本信息。
     *
     * @param accountId 账号 ID（如 A1001），大小写不敏感
     * @return 脱敏姓名、状态、会员等级与绑定手机号；账号不存在或参数为空时返回提示文案
     */
    @Tool("根据账号ID查询账户基本信息，返回脱敏姓名、账户状态、会员等级和脱敏手机号。可用示例账号ID：A1001、A1002")
    public String getAccountSummary(String accountId) {
        if (accountId == null || accountId.isBlank()) {
            return "请求参数缺少账号ID，请提供需要查询的账号ID（示例：A1001、A1002）。";
        }
        String normalizedId = accountId.trim().toUpperCase(Locale.ROOT);
        Account account = ACCOUNTS.get(normalizedId);
        if (account == null) {
            return "未找到账号 " + accountId + "，请确认账号ID是否正确。";
        }
        return "账号 " + normalizedId + "：姓名 " + account.maskedName()
                + "，状态 " + account.status()
                + "，会员等级 " + account.level()
                + "，绑定手机号 " + account.maskedPhone();
    }

    /**
     * 创建人工客服工单（演示实现：仅递增工单号，不落库）。
     *
     * @param accountId 账号 ID
     * @param issue     用户问题的简要描述
     * @return 含工单号的确认文案
     */
    @Tool("创建人工客服工单。accountId 为账号ID，issue 为用户问题的简要描述。返回工单号")
    public String createServiceTicket(String accountId, String issue) {
        int ticketNo = ticketSequence.incrementAndGet();
        return "已创建人工工单，工单号 T" + ticketNo + "。工单内容：账号 " + accountId + "，" + issue
                + "。人工客服将在24小时内跟进。";
    }
}
