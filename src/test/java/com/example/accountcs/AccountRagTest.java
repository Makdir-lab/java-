package com.example.accountcs;

import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.query.Query;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountRagTest {

    @Test
    void retrievesRelevantSegmentsForPasswordResetQuestion() {
        ContentRetriever retriever = AccountRag.createRetriever();

        List<Content> contents = retriever.retrieve(Query.from("忘记登录密码怎么重置？"));

        assertFalse(contents.isEmpty(), "应至少检索到一条知识片段");
        boolean mentionsPasswordGuide = contents.stream()
                .anyMatch(content -> content.textSegment().text().contains("忘记登录密码"));
        assertTrue(mentionsPasswordGuide, "检索结果应覆盖密码重置流程");
    }
}
