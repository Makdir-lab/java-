package com.example.accountcs.ai;

import com.example.accountcs.config.LlmProperties;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.service.AiServices;

import java.time.Duration;

/**
 * 对话模型与智能客服助手的构建工厂。
 *
 * <p>Spring 装配（{@code RagConfig}）与 CLI 离线模式共用同一套构建逻辑，
 * 保证两种运行方式的模型参数与助手能力一致。</p>
 */
public final class AssistantFactory {

    /** 每个会话保留的最大消息条数（用户消息 + 助手回复合计）。 */
    private static final int MEMORY_WINDOW_SIZE = 20;

    private AssistantFactory() {
    }

    /**
     * 创建 OpenAI 兼容协议的对话模型。
     *
     * @param properties 大模型连接配置
     * @return 对话模型实例
     */
    public static ChatModel createChatModel(LlmProperties properties) {
        return OpenAiChatModel.builder()
                .apiKey(properties.apiKey())
                .baseUrl(properties.baseUrl())
                .modelName(properties.modelName())
                .temperature(properties.temperature())
                .timeout(Duration.ofSeconds(properties.timeoutSeconds()))
                .maxRetries(properties.maxRetries())
                .build();
    }

    /**
     * 组装智能客服助手：对话模型 + RAG 检索器 + 工具集 + 按会话隔离的记忆窗口。
     *
     * @param chatModel        对话模型
     * @param contentRetriever 知识库检索器
     * @param accountTools     供大模型调用的业务工具集
     * @return 可用的智能客服助手
     */
    public static AccountAssistant createAssistant(ChatModel chatModel,
                                                   ContentRetriever contentRetriever,
                                                   AccountTools accountTools) {
        return AiServices.builder(AccountAssistant.class)
                .chatModel(chatModel)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.withMaxMessages(MEMORY_WINDOW_SIZE))
                .contentRetriever(contentRetriever)
                .tools(accountTools)
                .build();
    }
}
