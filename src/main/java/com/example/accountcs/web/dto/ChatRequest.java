package com.example.accountcs.web.dto;

/**
 * 对话请求体。
 *
 * @param sessionId 会话标识，可空；为空时服务端自动生成新会话
 * @param message   用户消息，不能为空
 */
public record ChatRequest(String sessionId, String message) {
}
