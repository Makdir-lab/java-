package com.example.accountcs;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.bgesmallzhv15.BgeSmallZhV15EmbeddingModel;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class AccountRag {

    private static final List<String> KNOWLEDGE_FILES = List.of(
            "knowledge/faq-login.md",
            "knowledge/account-lifecycle.md",
            "knowledge/security.md"
    );

    private AccountRag() {
    }

    public static EmbeddingModel createEmbeddingModel() {
        return new BgeSmallZhV15EmbeddingModel();
    }

    public static List<Document> loadKnowledge() {
        ClassLoader classLoader = AccountRag.class.getClassLoader();
        return KNOWLEDGE_FILES.stream()
                .map(path -> {
                    try (InputStream in = classLoader.getResourceAsStream(path)) {
                        if (in == null) {
                            throw new IllegalStateException("知识库文件不存在: " + path);
                        }
                        String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                        return Document.from(text, Metadata.from("source", path));
                    } catch (IOException e) {
                        throw new UncheckedIOException("读取知识库失败: " + path, e);
                    }
                })
                .toList();
    }

    public static ContentRetriever createRetriever() {
        EmbeddingModel embeddingModel = createEmbeddingModel();
        InMemoryEmbeddingStore<TextSegment> embeddingStore = new InMemoryEmbeddingStore<>();

        EmbeddingStoreIngestor.builder()
                .documentSplitter(DocumentSplitters.recursive(400, 80))
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStore)
                .build()
                .ingest(loadKnowledge());

        return EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(4)
                .minScore(0.55)
                .build();
    }
}
