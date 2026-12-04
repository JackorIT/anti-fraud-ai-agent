package com.zc.antifraud.rag;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * 反诈知识库向量存储配置（内存版）
 * 配置 app.vector-store=memory 时生效；默认使用 PGvector（见 PgVectorVectorStoreConfig）
 */
@Configuration
@ConditionalOnProperty(name = "app.vector-store", havingValue = "memory")
@Slf4j
public class AntiFraudVectorStoreConfig {

    @Resource
    private AntiFraudDocumentLoader antiFraudDocumentLoader;

    @Bean
    VectorStore antiFraudVectorStore(EmbeddingModel embeddingModel) {
        SimpleVectorStore vectorStore = SimpleVectorStore.builder(embeddingModel).build();
        List<Document> documents = antiFraudDocumentLoader.loadMarkdowns();
        if (!documents.isEmpty()) {
            vectorStore.add(documents);
            log.info("反诈向量库（内存）初始化完成，入库文档片段 {} 条", documents.size());
        }
        return vectorStore;
    }
}
