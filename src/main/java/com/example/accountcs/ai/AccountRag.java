package com.example.accountcs.ai;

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

/**
 * RAG（检索增强生成）基础设施：知识库加载、切分、向量化入库与检索器构建。
 *
 * <p>构建流程：classpath 下的 Markdown 知识库 → 递归切分（400 字符 / 重叠 80）
 * → 本地嵌入模型向量化 → 内存向量库。检索时返回相似度最高的 4 个片段，
 * 低于 0.55 的结果会被过滤，避免向大模型注入无关内容。</p>
 *
 * <p>当前使用进程内 {@link InMemoryEmbeddingStore} 与本地 ONNX 嵌入模型，
 * 无需外部服务与 API Key；生产环境可将向量库替换为 Milvus / PgVector / Elasticsearch 等。</p>
 */
public final class AccountRag {

    /** 参与构建索引的知识库文件清单（显式登记便于控制上线内容）。 */
    private static final List<String> KNOWLEDGE_FILES = List.of(
            "knowledge/faq-login.md",
            "knowledge/account-lifecycle.md",
            "knowledge/security.md"
    );

    /** 文档切分块大小（字符数）。 */
    private static final int CHUNK_SIZE = 400;

    /** 相邻切分块的重叠字符数，避免语义在块边界被截断。 */
    private static final int CHUNK_OVERLAP = 80;

    /** 每次检索返回的最大知识片段数。 */
    private static final int MAX_RESULTS = 4;

    /** 检索相似度阈值，低于该值的片段视为不相关。 */
    private static final double MIN_SCORE = 0.55;

    private AccountRag() {
    }

    /**
     * 创建本地嵌入模型（BGE-small-zh-v1.5）。
     *
     * <p>模型在进程内通过 ONNX Runtime 运行，首次使用会自动下载约 95MB 的模型文件。</p>
     *
     * @return 中文嵌入模型实例
     */
    public static EmbeddingModel createEmbeddingModel() {
        return new BgeSmallZhV15EmbeddingModel();
    }

    /**
     * 从 classpath 加载 {@link #KNOWLEDGE_FILES} 中登记的全部知识库文档。
     *
     * <p>每个文档写入 {@code source} 元数据（classpath 路径），用于检索结果溯源。</p>
     *
     * @return 已加载的知识库文档列表
     */
    public static List<Document> loadKnowledge() {
        return KNOWLEDGE_FILES.stream()
                .map(AccountRag::loadDocument)
                .toList();
    }

    /**
     * 加载、切分并向量化全部知识库，构建带相似度阈值的检索器。
     *
     * @return 知识库向量检索器
     */
    public static ContentRetriever createRetriever() {
        EmbeddingModel embeddingModel = createEmbeddingModel();
        InMemoryEmbeddingStore<TextSegment> embeddingStore = new InMemoryEmbeddingStore<>();

        // 切分 → 向量化 → 入库，一次完成全量索引构建
        EmbeddingStoreIngestor.builder()
                .documentSplitter(DocumentSplitters.recursive(CHUNK_SIZE, CHUNK_OVERLAP))
                .embeddingModel(embeddingModel)
                .embeddingStore(embeddingStore)
                .build()
                .ingest(loadKnowledge());

        return EmbeddingStoreContentRetriever.builder()
                .embeddingStore(embeddingStore)
                .embeddingModel(embeddingModel)
                .maxResults(MAX_RESULTS)
                .minScore(MIN_SCORE)
                .build();
    }

    /**
     * 加载单个 classpath 知识库文件为文档。
     *
     * @param path classpath 相对路径，如 {@code knowledge/faq-login.md}
     * @return 附有 {@code source} 元数据的文档
     */
    private static Document loadDocument(String path) {
        ClassLoader classLoader = AccountRag.class.getClassLoader();
        try (InputStream in = classLoader.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("知识库文件不存在: " + path);
            }
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return Document.from(text, Metadata.from("source", path));
        } catch (IOException e) {
            throw new UncheckedIOException("读取知识库失败: " + path, e);
        }
    }
}
