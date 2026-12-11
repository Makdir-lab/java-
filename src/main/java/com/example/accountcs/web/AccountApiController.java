package com.example.accountcs.web;

import com.example.accountcs.ai.AccountAssistant;
import com.example.accountcs.exception.AssistantInvocationException;
import com.example.accountcs.exception.LlmNotConfiguredException;
import com.example.accountcs.web.dto.ChatRequest;
import com.example.accountcs.web.dto.ChatResponse;
import com.example.accountcs.web.dto.KnowledgeHit;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.ContentMetadata;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.query.Query;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * 账户智能客服 REST 接口。
 *
 * <ul>
 *   <li>{@code POST /api/chat}：RAG + 工具 + 按会话记忆的智能客服对话；</li>
 *   <li>{@code GET /api/knowledge/search}：知识库向量检索（调试用，不调用大模型）。</li>
 * </ul>
 */
@RestController
@RequestMapping("/api")
public class AccountApiController {

    /** 检索接口未指定 topK 时的默认返回条数。 */
    private static final String DEFAULT_TOP_K = "4";

    private final AccountAssistant assistant;
    private final ContentRetriever contentRetriever;

    public AccountApiController(AccountAssistant assistant, ContentRetriever contentRetriever) {
        this.assistant = assistant;
        this.contentRetriever = contentRetriever;
    }

    /**
     * 智能客服对话。
     *
     * @param request 对话请求（message 必填，sessionId 可空）
     * @return 实际会话 ID 与助手回答
     */
    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        if (request.message() == null || request.message().isBlank()) {
            throw new IllegalArgumentException("message 不能为空");
        }
        String sessionId = request.sessionId() == null || request.sessionId().isBlank()
                ? UUID.randomUUID().toString()
                : request.sessionId().strip();
        String reply;
        try {
            reply = assistant.chat(sessionId, request.message().strip());
        } catch (LlmNotConfiguredException e) {
            throw e; // 保留 503 语义，避免被下方兜底分支包装成 502
        } catch (RuntimeException e) {
            throw new AssistantInvocationException(
                    "调用大模型失败：" + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()), e);
        }
        return new ChatResponse(sessionId, reply);
    }

    /**
     * 知识库向量检索。
     *
     * @param query 检索关键词
     * @param topK  返回条数上限，默认 4
     * @return 按相似度降序排列的命中片段
     */
    @GetMapping("/knowledge/search")
    public List<KnowledgeHit> search(@RequestParam("q") String query,
                                     @RequestParam(name = "topK", defaultValue = DEFAULT_TOP_K) int topK) {
        if (query.isBlank()) {
            throw new IllegalArgumentException("q 不能为空");
        }
        return contentRetriever.retrieve(Query.from(query)).stream()
                .limit(Math.max(1, topK))
                .map(AccountApiController::toHit)
                .toList();
    }

    /**
     * 将检索结果转换为接口 DTO。
     *
     * @param content 检索命中的知识片段
     * @return 检索命中 DTO
     */
    private static KnowledgeHit toHit(Content content) {
        Object score = content.metadata().get(ContentMetadata.SCORE);
        return new KnowledgeHit(
                content.textSegment().metadata().getString("source"),
                score instanceof Number number ? number.doubleValue() : null,
                content.textSegment().text());
    }
}
