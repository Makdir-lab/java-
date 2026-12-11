package com.example.accountcs.config;

import com.example.accountcs.AccountAssistant;
import com.example.accountcs.AccountRag;
import com.example.accountcs.AccountTools;
import com.example.accountcs.LlmNotConfiguredException;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.service.AiServices;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.time.Duration;

@Configuration
@EnableConfigurationProperties(LlmProperties.class)
public class RagConfig {

    @Bean
    public ContentRetriever contentRetriever() {
        return AccountRag.createRetriever();
    }

    @Bean
    public AccountTools accountTools() {
        return new AccountTools();
    }

    @Bean
    public AccountAssistant accountAssistant(LlmProperties llm,
                                             ContentRetriever contentRetriever,
                                             AccountTools accountTools) {
        if (!StringUtils.hasText(llm.apiKey())) {
            return (sessionId, message) -> {
                throw new LlmNotConfiguredException(
                        "服务端未配置 LLM_API_KEY，聊天接口暂不可用；请在环境变量或 application.yml 中配置后重启。");
            };
        }

        ChatModel chatModel = OpenAiChatModel.builder()
                .apiKey(llm.apiKey())
                .baseUrl(llm.baseUrl())
                .modelName(llm.modelName())
                .temperature(llm.temperature())
                .timeout(Duration.ofSeconds(llm.timeoutSeconds()))
                .maxRetries(llm.maxRetries())
                .build();

        return AiServices.builder(AccountAssistant.class)
                .chatModel(chatModel)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.withMaxMessages(20))
                .contentRetriever(contentRetriever)
                .tools(accountTools)
                .build();
    }
}
