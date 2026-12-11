package com.example.accountcs.config;

import com.example.accountcs.ai.AccountAssistant;
import com.example.accountcs.ai.AccountRag;
import com.example.accountcs.ai.AccountTools;
import com.example.accountcs.ai.AssistantFactory;
import com.example.accountcs.exception.LlmNotConfiguredException;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI 相关 Bean 的装配配置。
 *
 * <p>装配顺序：知识库检索器 → 业务工具集 → 智能客服助手。未配置 API Key 时，
 * 助手退化为「始终抛 {@link LlmNotConfiguredException}」的占位实现，
 * 保证检索等不依赖大模型的能力仍可用、应用也能正常启动。</p>
 */
@Configuration
@EnableConfigurationProperties(LlmProperties.class)
public class RagConfig {

    /**
     * 知识库检索器（进程内向量库，应用生命周期内复用，避免重复构建索引）。
     *
     * @return 知识库向量检索器
     */
    @Bean
    public ContentRetriever contentRetriever() {
        return AccountRag.createRetriever();
    }

    /**
     * 大模型可调用的业务工具集。
     *
     * @return 账户查询与工单工具
     */
    @Bean
    public AccountTools accountTools() {
        return new AccountTools();
    }

    /**
     * 智能客服助手（RAG + 工具 + 按会话隔离的记忆窗口）。
     *
     * @param llm              大模型配置
     * @param contentRetriever 知识库检索器
     * @param accountTools     业务工具集
     * @return 助手实例；未配置 API Key 时为抛 503 异常的占位实现
     */
    @Bean
    public AccountAssistant accountAssistant(LlmProperties llm,
                                             ContentRetriever contentRetriever,
                                             AccountTools accountTools) {
        if (!llm.hasApiKey()) {
            // 占位实现：调用聊天接口时抛出 503 语义异常，而不是让应用启动失败
            return (sessionId, message) -> {
                throw new LlmNotConfiguredException(
                        "服务端未配置 LLM_API_KEY，聊天接口暂不可用；请在环境变量或 application.yml 中配置后重启。");
            };
        }
        return AssistantFactory.createAssistant(
                AssistantFactory.createChatModel(llm), contentRetriever, accountTools);
    }
}
