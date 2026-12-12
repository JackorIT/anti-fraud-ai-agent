package com.zc.antifraud.rag;

import com.zc.antifraud.config.EmbeddingModelConfig;
import com.zc.antifraud.config.HashEmbeddingModel;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.pgvector.PgVectorStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.springframework.ai.vectorstore.pgvector.PgVectorStore.PgDistanceType.COSINE_DISTANCE;
import static org.springframework.ai.vectorstore.pgvector.PgVectorStore.PgIndexType.HNSW;

/**
 * 反诈知识库向量存储配置（PGvector 版）
 * 默认生效；配置 app.vector-store=memory 可切回内存向量库
 */
@Configuration
@ConditionalOnProperty(name = "app.vector-store", havingValue = "pgvector", matchIfMissing = true)
@Slf4j
public class PgVectorVectorStoreConfig {

    // 与 PgVectorStore 默认表名保持一致
    private static final String VECTOR_TABLE = "vector_store";

    @Resource
    private AntiFraudDocumentLoader antiFraudDocumentLoader;

    @Bean
    public VectorStore antiFraudVectorStore(JdbcTemplate jdbcTemplate, EmbeddingModel embeddingModel) {
        List<Document> documents = antiFraudDocumentLoader.loadMarkdowns();
        try {
            // 入库前先试算一次，提前发现向量模型不可用或维度与向量表不一致
            float[] vector = embeddingModel.embed("反诈知识库初始化测试");
            if (vector.length != EmbeddingModelConfig.EMBEDDING_DIMENSIONS) {
                throw new IllegalStateException("向量模型输出 " + vector.length + " 维，与向量表的 "
                        + EmbeddingModelConfig.EMBEDDING_DIMENSIONS + " 维不一致");
            }
            return load(jdbcTemplate, embeddingModel, documents);
        } catch (Exception e) {
            // 哈希向量自身出错说明不是向量模型的问题，直接抛出，避免重复尝试
            if (embeddingModel instanceof HashEmbeddingModel) {
                throw e;
            }
            // 向量模型不可用时回退为本地哈希向量，保证应用可以正常启动
            log.warn("向量模型不可用（{}），回退为本地哈希向量，请检查 app.embedding 配置、API Key 与向量维度", e.getMessage());
            return load(jdbcTemplate, new HashEmbeddingModel(EmbeddingModelConfig.EMBEDDING_DIMENSIONS), documents);
        }
    }

    private VectorStore load(JdbcTemplate jdbcTemplate, EmbeddingModel embeddingModel, List<Document> documents) {
        PgVectorStore pgVectorStore = PgVectorStore.builder(jdbcTemplate, embeddingModel)
                .dimensions(EmbeddingModelConfig.EMBEDDING_DIMENSIONS)
                .distanceType(COSINE_DISTANCE)       // Optional: defaults to COSINE_DISTANCE
                .indexType(HNSW)                     // Optional: defaults to HNSW
                .initializeSchema(true)              // Optional: defaults to false
                .schemaName("public")                // Optional: defaults to "public"
                .vectorTableName(VECTOR_TABLE)        // Optional: defaults to "vector_store"
                .maxDocumentBatchSize(10000)         // Optional: defaults to 10000
                .build();
        // PgVectorStore 默认在 Bean 初始化完成后才建表；这里先手动完成表结构初始化（建表 + HNSW 索引）
        pgVectorStore.afterPropertiesSet();
        // 知识库在每次启动时全量重建，先清空旧数据，避免数据库中不断累积重复的文档片段
        jdbcTemplate.update("DELETE FROM " + VECTOR_TABLE);
        pgVectorStore.add(documents);
        log.info("反诈向量库（PGvector）初始化完成，入库文档片段 {} 条", documents.size());
        return pgVectorStore;
    }
}
