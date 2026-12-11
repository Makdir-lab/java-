package com.example.accountcs;

import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.ContentMetadata;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.query.Query;
import dev.langchain4j.service.AiServices;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

public class AccountCsDemo {

    public static void main(String[] args) {
        boolean retrieveOnly = Arrays.asList(args).contains("--retrieve");
        String apiKey = System.getenv("LLM_API_KEY");

        System.out.println("正在加载知识库并构建向量索引（首次运行需初始化本地嵌入模型，请稍候）...");
        ContentRetriever retriever = AccountRag.createRetriever();

        if (retrieveOnly || apiKey == null || apiKey.isBlank()) {
            if (!retrieveOnly) {
                System.out.println("未检测到环境变量 LLM_API_KEY，先运行离线检索演示（不调用大模型）。\n");
            }
            runRetrievalDemo(retriever);
            return;
        }

        runChat(retriever, apiKey);
    }

    private static void runRetrievalDemo(ContentRetriever retriever) {
        List<String> questions = List.of(
                "忘记登录密码怎么重置？",
                "账户被冻结了如何解冻？",
                "收不到短信验证码怎么办？"
        );

        for (String question : questions) {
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
                        brief(content.textSegment().text(), 120));
            }
            System.out.println();
        }
        System.out.println("提示：配置环境变量 LLM_API_KEY（及可选的 LLM_BASE_URL / LLM_MODEL）后可运行完整对话模式，详见 README.md。");
    }

    private static void runChat(ContentRetriever retriever, String apiKey) {
        ChatModel chatModel = OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(envOrDefault("LLM_BASE_URL", "https://api.openai.com/v1"))
                .modelName(envOrDefault("LLM_MODEL", "gpt-4o-mini"))
                .temperature(0.3)
                .timeout(Duration.ofSeconds(60))
                .maxRetries(1)
                .build();

        AccountAssistant assistant = AiServices.builder(AccountAssistant.class)
                .chatModel(chatModel)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.withMaxMessages(20))
                .contentRetriever(retriever)
                .tools(new AccountTools())
                .build();

        System.out.println("\n=== 账户中心智能客服（输入 exit 退出）===");
        System.out.println("示例问题：");
        System.out.println("  - 忘记登录密码了怎么办？");
        System.out.println("  - 帮我查一下账号 A1001 的状态");
        System.out.println("  - 账户被冻结如何解冻？");

        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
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
                System.out.println("客服：" + assistant.chat("cli-session", input));
            } catch (RuntimeException e) {
                System.out.println("客服：抱歉，服务暂时不可用（" + e.getMessage() + "），请稍后重试或创建人工工单。");
            }
        }
    }

    private static String envOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private static String brief(String text, int maxLength) {
        String flat = text.replaceAll("\\s+", " ").strip();
        return flat.length() <= maxLength ? flat : flat.substring(0, maxLength) + "…";
    }
}
