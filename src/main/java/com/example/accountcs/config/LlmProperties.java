package com.example.accountcs.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "llm")
public record LlmProperties(
        @DefaultValue("") String apiKey,
        @DefaultValue("https://api.openai.com/v1") String baseUrl,
        @DefaultValue("gpt-4o-mini") String modelName,
        @DefaultValue("0.3") double temperature,
        @DefaultValue("60") int timeoutSeconds,
        @DefaultValue("1") int maxRetries
) {
}
