package com.example.accountcs.web.dto;

/**
 * 对话响应体。
 *
 * @param sessionId 实际使用的会话标识（请求未携带时为服务端新生成的）
 * @param reply     助手回答
 */
public record ChatResponse(String sessionId, String reply) {
}
