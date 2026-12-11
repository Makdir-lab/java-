package com.example.accountcs.exception;

import java.io.Serial;

/**
 * 调用大模型 / 智能客服助手失败时抛出（网络异常、鉴权失败、限流等）。
 *
 * <p>由 {@code ApiExceptionHandler} 映射为 HTTP 502。</p>
 */
public class AssistantInvocationException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * @param message 面向调用方的错误描述
     * @param cause   原始异常
     */
    public AssistantInvocationException(String message, Throwable cause) {
        super(message, cause);
    }
}
