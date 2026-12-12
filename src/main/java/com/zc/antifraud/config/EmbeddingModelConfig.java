package com.zc.antifraud.config;

import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import com.alibaba.cloud.ai.dashscope.embedding.DashScopeEmbeddingModel;
import com.alibaba.cloud.ai.dashscope.embedding.DashScopeEmbeddingOptions;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.MetadataMode;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * 向量模型配置
 * 通过 app.embedding 选择向量模型：dashscope（阿里云百炼的向量模型）/ 其余值使用本地哈希向量兜底。
 */
@Configuration
@Slf4j
public class EmbeddingModelConfig {

    // 向量表 vector_store 的列宽，向量模型必须输出相同维度
    public static final int EMBEDDING_DIMENSIONS = 1536;

    @Bean
    public EmbeddingModel embeddingModel(
            @Value("${app.embedding:mock}") String provider,
            @Value("${spring.ai.dashscope.api-key:}") String apiKey,
            @Value("${app.embedding-model:text-embedding-v4}") String model,
            @Value("${app.embedding-dimensions:" + EMBEDDING_DIMENSIONS + "}") int dimensions) {
        if (!"dashscope".equalsIgnoreCase(provider)) {
            log.warn("未启用真实向量模型（app.embedding={}），使用本地哈希向量兜底，只能做粗略的字面匹配", provider);
            return new HashEmbeddingModel(EMBEDDING_DIMENSIONS);
        }
        if (!StringUtils.hasText(apiKey)) {
            log.warn("app.embedding=dashscope 但未配置 spring.ai.dashscope.api-key，使用本地哈希向量兜底");
            return new HashEmbeddingModel(EMBEDDING_DIMENSIONS);
        }
        DashScopeEmbeddingOptions options = new DashScopeEmbeddingOptions();
        options.setModel(model);
        if (dimensions > 0) {
            options.setDimensions(dimensions);
        }
        DashScopeApi dashScopeApi = DashScopeApi.builder()
                .apiKey(apiKey)
                .build();
        log.info("使用阿里云百炼向量模型: {}（{} 维）", model, dimensions);
        return new DashScopeEmbeddingModel(dashScopeApi, MetadataMode.EMBED, options);
    }
}
