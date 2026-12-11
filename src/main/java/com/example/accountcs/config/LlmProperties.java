package com.example.accountcs.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * 大模型连接配置，前缀 {@code llm.*}，支持通过环境变量覆盖（见 application.yml）。
 *
 * <p>Spring 运行环境由配置文件绑定；CLI 离线模式通过 {@link #fromEnvironment()} 构造。</p>
 *
 * @param apiKey         API Key；为空时聊天能力不可用（知识库检索不受影响）
 * @param baseUrl        OpenAI 兼容接口地址
 * @param modelName      模型名称
 * @param temperature    采样温度，越低回答越稳定
 * @param timeoutSeconds 单次调用超时时间（秒）
 * @param maxRetries     调用失败重试次数
 */
@ConfigurationProperties(prefix = "llm")
public record LlmProperties(
        @DefaultValue("") String apiKey,
        @DefaultValue("https://api.openai.com/v1") String baseUrl,
        @DefaultValue("gpt-4o-mini") String modelName,
        @DefaultValue("0.3") double temperature,
        @DefaultValue("60") int timeoutSeconds,
        @DefaultValue("1") int maxRetries
) {

    private static final String ENV_API_KEY = "LLM_API_KEY";
    private static final String ENV_BASE_URL = "LLM_BASE_URL";
    private static final String ENV_MODEL = "LLM_MODEL";

    // 与 @DefaultValue / application.yml 中的缺省值保持一致
    private static final String DEFAULT_BASE_URL = "https://api.openai.com/v1";
    private static final String DEFAULT_MODEL = "gpt-4o-mini";
    private static final double DEFAULT_TEMPERATURE = 0.3;
    private static final int DEFAULT_TIMEOUT_SECONDS = 60;
    private static final int DEFAULT_MAX_RETRIES = 1;

    /**
     * 是否已配置可用的 API Key。
     *
     * @return {@code true} 表示可以调用大模型
     */
    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }

    /**
     * 从环境变量构造配置，供 CLI 等非 Spring 场景使用。
     *
     * @return 基于环境变量的配置；未设置的项使用默认值
     */
    public static LlmProperties fromEnvironment() {
        return new LlmProperties(
                envOrDefault(ENV_API_KEY, ""),
                envOrDefault(ENV_BASE_URL, DEFAULT_BASE_URL),
                envOrDefault(ENV_MODEL, DEFAULT_MODEL),
                DEFAULT_TEMPERATURE,
                DEFAULT_TIMEOUT_SECONDS,
                DEFAULT_MAX_RETRIES);
    }

    private static String envOrDefault(String name, String defaultValue) {
        String value = System.getenv(name);
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }
}
