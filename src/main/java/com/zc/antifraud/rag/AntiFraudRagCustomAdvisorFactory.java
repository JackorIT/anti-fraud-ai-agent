package com.zc.antifraud.rag;

import org.springframework.ai.chat.client.advisor.api.Advisor;
import org.springframework.ai.rag.advisor.RetrievalAugmentationAdvisor;
import org.springframework.ai.rag.retrieval.search.DocumentRetriever;
import org.springframework.ai.rag.retrieval.search.VectorStoreDocumentRetriever;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;

/**
 * 创建自定义的 RAG 检索增强顾问的工厂（反诈知识库）
 */
public class AntiFraudRagCustomAdvisorFactory {

    /**
     * 创建自定义的 RAG 检索增强顾问
     *
     * @param vectorStore 向量存储
     * @param category    文档分类（对应 AntiFraudDocumentLoader 写入的 category 元信息）
     * @return 自定义的 RAG 检索增强顾问
     */
    public static Advisor createAntiFraudRagCustomAdvisor(VectorStore vectorStore, String category) {
        // 过滤特定分类的文档
        Filter.Expression expression = new FilterExpressionBuilder()
                .eq("category", category)
                .build();
        // 创建文档检索器
        DocumentRetriever documentRetriever = VectorStoreDocumentRetriever.builder()// 向量存储文档检索器
                .vectorStore(vectorStore)// 向量存储
                .filterExpression(expression) // 过滤条件
                .similarityThreshold(0.5) // 相似度阈值
                .topK(3) // 返回文档数量
                .build();
        return RetrievalAugmentationAdvisor.builder()// 创建检索增强顾问
                .documentRetriever(documentRetriever)// 文档检索器
                .queryAugmenter(AntiFraudContextualQueryAugmenterFactory.createInstance())// 查询增强器
                .build();
    }
}
