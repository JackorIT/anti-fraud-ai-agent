package com.zc.antifraud.rag;

import jakarta.annotation.Resource;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

/**
 * PGvector 向量存储测试（需要 app.vector-store=pgvector，默认即为此配置）
 */
@SpringBootTest
class PgVectorVectorStoreConfigTest {

    @Resource
    private VectorStore antiFraudVectorStore;

    @Test
    void pgVectorVectorStore() {
        List<Document> documents = List.of(
                new Document("刷单返利诈骗：先垫付资金做任务，再以返佣为诱饵", java.util.Map.of("category", "anti-fraud")),
                new Document("冒充公检法诈骗：自称警察或检察官，要求转账到所谓的安全账户"),
                new Document("虚假投资理财诈骗：拉进投资群，冒充导师带单，声称稳赚不赔", java.util.Map.of("category", "anti-fraud")));
        // 添加文档
        antiFraudVectorStore.add(documents);
        // 相似度查询
        List<Document> results = antiFraudVectorStore.similaritySearch(SearchRequest.builder().query("有人冒充警察让我转账").topK(3).build());
        Assertions.assertNotNull(results);
    }
}
