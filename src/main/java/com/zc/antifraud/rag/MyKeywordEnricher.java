package com.zc.antifraud.rag;

import org.springframework.ai.document.Document;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 文档元信息增强器（为文档补充元信息）
 */
@Component
public class MyKeywordEnricher {

    public List<Document> enrichDocuments(List<Document> documents) {
        return documents;
    }
}
