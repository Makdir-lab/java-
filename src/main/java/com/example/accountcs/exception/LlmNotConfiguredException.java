package com.example.accountcs.exception;

import java.io.Serial;

/**
 * 服务端未配置大模型（缺少 API Key）时抛出。
 *
 * <p>由 {@code ApiExceptionHandler} 映射为 HTTP 503；知识库检索等不依赖大模型的能力不受影响。</p>
 */
public class LlmNotConfiguredException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * @param message 面向调用方的错误描述
     */
    public LlmNotConfiguredException(String message) {
        super(message);
    }
}
