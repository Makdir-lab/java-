package com.example.accountcs.web;

import com.example.accountcs.exception.AssistantInvocationException;
import com.example.accountcs.exception.LlmNotConfiguredException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * REST 接口统一异常处理，所有错误响应体均为 {@code {"error": "..."}} 格式。
 *
 * <p>状态码映射：</p>
 * <ul>
 *   <li>400：参数缺失 / 请求体格式错误；</li>
 *   <li>502：调用大模型失败；</li>
 *   <li>503：服务端未配置大模型 API Key；</li>
 *   <li>500：其他未预期异常（记录错误日志，不向客户端暴露内部细节）。</li>
 * </ul>
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** 未配置大模型 Key：聊天能力不可用。 */
    @ExceptionHandler(LlmNotConfiguredException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public Map<String, String> handleLlmNotConfigured(LlmNotConfiguredException e) {
        return errorResponse(e);
    }

    /** 业务参数校验失败。 */
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleIllegalArgument(IllegalArgumentException e) {
        return errorResponse(e);
    }

    /** 请求体 JSON 解析失败或缺少查询参数。 */
    @ExceptionHandler({HttpMessageNotReadableException.class, MissingServletRequestParameterException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> handleMalformedRequest(Exception e) {
        return Map.of("error", "请求格式错误：" + messageOf(e));
    }

    /** 大模型调用失败（网络、鉴权、限流等）。 */
    @ExceptionHandler(AssistantInvocationException.class)
    @ResponseStatus(HttpStatus.BAD_GATEWAY)
    public Map<String, String> handleAssistantFailure(AssistantInvocationException e) {
        return errorResponse(e);
    }

    /** 兜底处理：记录日志并返回通用错误，避免内部异常细节泄露给客户端。 */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Map<String, String> handleUnexpected(Exception e) {
        log.error("接口处理出现未预期异常", e);
        return Map.of("error", "服务端内部错误，请稍后重试");
    }

    private static Map<String, String> errorResponse(Exception e) {
        return Map.of("error", messageOf(e));
    }

    private static String messageOf(Exception e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }
}
