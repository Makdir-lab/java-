package com.example.accountcs.cli;

import com.example.accountcs.ai.AccountAssistant;
import com.example.accountcs.ai.AccountRag;
import com.example.accountcs.ai.AccountTools;
import com.example.accountcs.ai.AssistantFactory;
import com.example.accountcs.config.LlmProperties;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.ContentMetadata;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.query.Query;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

/**
 * CLI 演示入口，无需启动 Spring 容器即可体验 RAG 检索与智能客服。
 *
 * <p>运行模式：</p>
 * <ul>
 *   <li>离线检索：显式传入 {@code --retrieve}，或未配置 {@code LLM_API_KEY} 时自动回退；
 *       仅执行知识库向量检索，不调用大模型；</li>
 *   <li>交互对话：配置 {@code LLM_API_KEY}（可选 {@code LLM_BASE_URL} / {@code LLM_MODEL}）后，
 *       使用与 REST 接口一致的 RAG + 工具 + 会话记忆能力。</li>
 * </ul>
 *
 * <p>启动方式：{@code mvn compile exec:java}。</p>
 */
public final class AccountCsDemo {

    /** 命令行参数：仅运行离线检索演示。 */
    private static final String RETRIEVE_ONLY_FLAG = "--retrieve";

    /** CLI 单用户场景使用的固定会话 ID。 */
    private static final String CLI_SESSION_ID = "cli-session";

    /** 离线检索演示的问题列表。 */
    private static final List<String> DEMO_QUESTIONS = List.of(
            "忘记登录密码怎么重置？",
            "账户被冻结了如何解冻？",
            "收不到短信验证码怎么办？"
    );

    /** 检索结果摘要输出的最大字符数。 */
    private static final int BRIEF_MAX_LENGTH = 120;

    private AccountCsDemo() {
    }

    public static void main(String[] args) {
        boolean retrieveOnly = Arrays.asList(args).contains(RETRIEVE_ONLY_FLAG);
        LlmProperties llm = LlmProperties.fromEnvironment();

        System.out.println("正在加载知识库并构建向量索引（首次运行需初始化本地嵌入模型，请稍候）...");
        ContentRetriever retriever = AccountRag.createRetriever();

        if (retrieveOnly || !llm.hasApiKey()) {
            if (!retrieveOnly) {
                System.out.println("未检测到环境变量 LLM_API_KEY，先运行离线检索演示（不调用大模型）。\n");
            }
            runRetrievalDemo(retriever);
            return;
        }

        runChat(retriever, llm);
    }

    /**
     * 离线检索演示：对固定问题集执行向量检索并打印命中片段。
     *
     * @param retriever 知识库检索器
     */
    private static void runRetrievalDemo(ContentRetriever retriever) {
        for (String question : DEMO_QUESTIONS) {
            System.out.println("问题：" + question);
            List<Content> contents = retriever.retrieve(Query.from(question));
            if (contents.isEmpty()) {
                System.out.println("  （未检索到相关内容）");
            }
            for (Content content : contents) {
                Object score = content.metadata().get(ContentMetadata.SCORE);
                String source = content.textSegment().metadata().getString("source");
                System.out.printf("  [相似度 %.2f] %s%n    %s%n",
                        score instanceof Number number ? number.doubleValue() : 0.0,
                        source,
                        brief(content.textSegment().text(), BRIEF_MAX_LENGTH));
            }
            System.out.println();
        }
        System.out.println("提示：配置环境变量 LLM_API_KEY（及可选的 LLM_BASE_URL / LLM_MODEL）后可运行完整对话模式，详见 README.md。");
    }

    /**
     * 交互式对话：读取控制台输入，逐轮调用智能客服助手。
     *
     * @param retriever 知识库检索器
     * @param llm       已确认包含 API Key 的大模型配置
     */
    private static void runChat(ContentRetriever retriever, LlmProperties llm) {
        AccountAssistant assistant = AssistantFactory.createAssistant(
                AssistantFactory.createChatModel(llm), retriever, new AccountTools());

        System.out.println("\n=== 账户中心智能客服（输入 exit 退出）===");
        System.out.println("示例问题：");
        System.out.println("  - 忘记登录密码了怎么办？");
        System.out.println("  - 帮我查一下账号 A1001 的状态");
        System.out.println("  - 账户被冻结如何解冻？");

        try (Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)) {
            while (true) {
                System.out.print("\n用户：");
                if (!scanner.hasNextLine()) {
                    break;
                }
                String input = scanner.nextLine().strip();
                if (input.isEmpty()) {
                    continue;
                }
                if ("exit".equalsIgnoreCase(input) || "quit".equalsIgnoreCase(input)) {
                    System.out.println("客服：感谢您的咨询，再见！");
                    break;
                }
                try {
                    System.out.println("客服：" + assistant.chat(CLI_SESSION_ID, input));
                } catch (RuntimeException e) {
                    System.out.println("客服：抱歉，服务暂时不可用（" + e.getMessage() + "），请稍后重试或创建人工工单。");
                }
            }
        }
    }

    /**
     * 将多行文本压缩为单行并截断到指定长度，便于终端展示。
     *
     * @param text      原始文本
     * @param maxLength 最大字符数
     * @return 单行摘要文本
     */
    private static String brief(String text, int maxLength) {
        String flat = text.replaceAll("\\s+", " ").strip();
        return flat.length() <= maxLength ? flat : flat.substring(0, maxLength) + "…";
    }
}
