package com.example.accountcs.web;

import com.example.accountcs.AccountAssistant;
import com.example.accountcs.AssistantInvocationException;
import com.example.accountcs.LlmNotConfiguredException;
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

@RestController
@RequestMapping("/api")
public class AccountApiController {

    private final AccountAssistant assistant;
    private final ContentRetriever contentRetriever;

    public AccountApiController(AccountAssistant assistant, ContentRetriever contentRetriever) {
        this.assistant = assistant;
        this.contentRetriever = contentRetriever;
    }

    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        if (request.message() == null || request.message().isBlank()) {
            throw new IllegalArgumentException("message 不能为空");
        }
        String sessionId = request.sessionId() == null || request.sessionId().isBlank()
                ? UUID.randomUUID().toString()
                : request.sessionId().trim();
        String reply;
        try {
            reply = assistant.chat(sessionId, request.message().strip());
        } catch (LlmNotConfiguredException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new AssistantInvocationException(
                    "调用大模型失败：" + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()), e);
        }
        return new ChatResponse(sessionId, reply);
    }

    @GetMapping("/knowledge/search")
    public List<KnowledgeHit> search(@RequestParam("q") String query,
                                     @RequestParam(name = "topK", defaultValue = "4") int topK) {
        if (query.isBlank()) {
            throw new IllegalArgumentException("q 不能为空");
        }
        return contentRetriever.retrieve(Query.from(query)).stream()
                .limit(Math.max(1, topK))
                .map(AccountApiController::toHit)
                .toList();
    }

    private static KnowledgeHit toHit(Content content) {
        Object score = content.metadata().get(ContentMetadata.SCORE);
        return new KnowledgeHit(
                content.textSegment().metadata().getString("source"),
                score instanceof Number number ? number.doubleValue() : null,
                content.textSegment().text());
    }

    public record ChatRequest(String sessionId, String message) {
    }

    public record ChatResponse(String sessionId, String reply) {
    }

    public record KnowledgeHit(String source, Double score, String text) {
    }
}
