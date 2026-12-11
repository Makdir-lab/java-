package com.example.accountcs;

import dev.langchain4j.agent.tool.Tool;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public class AccountTools {

    private static final Map<String, Account> ACCOUNTS = Map.of(
            "A1001", new Account("张*华", "正常", "黄金会员", "138****1234"),
            "A1002", new Account("李*", "冻结", "普通会员", "139****8888")
    );

    private final AtomicInteger ticketSequence = new AtomicInteger(5000);

    private record Account(String maskedName, String status, String level, String maskedPhone) {
    }

    @Tool("根据账号ID查询账户基本信息，返回脱敏姓名、账户状态、会员等级和脱敏手机号。可用示例账号ID：A1001、A1002")
    public String getAccountSummary(String accountId) {
        Account account = ACCOUNTS.get(accountId.trim().toUpperCase());
        if (account == null) {
            return "未找到账号 " + accountId + "，请确认账号ID是否正确。";
        }
        return "账号 " + accountId + "：姓名 " + account.maskedName()
                + "，状态 " + account.status()
                + "，会员等级 " + account.level()
                + "，绑定手机号 " + account.maskedPhone();
    }

    @Tool("创建人工客服工单。accountId 为账号ID，issue 为用户问题的简要描述。返回工单号")
    public String createServiceTicket(String accountId, String issue) {
        int ticketNo = ticketSequence.incrementAndGet();
        return "已创建人工工单，工单号 T" + ticketNo + "。工单内容：账号 " + accountId + "，" + issue
                + "。人工客服将在24小时内跟进。";
    }
}
