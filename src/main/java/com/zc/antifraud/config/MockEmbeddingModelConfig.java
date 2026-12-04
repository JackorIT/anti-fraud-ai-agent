package com.zc.antifraud.config;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * Mock Embedding Model for local development.
 * Only activates when no other EmbeddingModel bean is available
 * (e.g., DashScope or Ollama auto-configuration).
 * <p>
 * 说明：DeepSeek 不提供向量（Embedding）接口，所以在没有其他 EmbeddingModel 时会使用本类。
 * 这里基于字符做哈希向量，只能做粗略的字面匹配，保证相似度检索不报错；
 * 若要准确的语义检索，请配置真实的 Embedding 模型（如 DashScope 或 Ollama）。
 */
@Configuration
public class MockEmbeddingModelConfig {

    private static final int DIMENSIONS = 1536;

    @Bean
    @ConditionalOnMissingBean(EmbeddingModel.class)
    public EmbeddingModel mockEmbeddingModel() {
        return new EmbeddingModel() {
            @Override
            public float[] embed(String text) {
                return hashEmbed(text);
            }

            @Override
            public float[] embed(Document document) {
                return hashEmbed(document.getText());
            }

            @Override
            public List<float[]> embed(List<String> texts) {
                List<float[]> result = new ArrayList<>();
                for (String text : texts) {
                    result.add(hashEmbed(text));
                }
                return result;
            }

            @Override
            public EmbeddingResponse call(EmbeddingRequest request) {
                List<org.springframework.ai.embedding.Embedding> embeddings = new ArrayList<>();
                for (int i = 0; i < request.getInstructions().size(); i++) {
                    embeddings.add(new org.springframework.ai.embedding.Embedding(hashEmbed(request.getInstructions().get(i)), i));
                }
                return new EmbeddingResponse(embeddings);
            }
        };
    }

    /**
     * 基于字符（单字 + 相邻两字）哈希生成归一化向量
     */
    private static float[] hashEmbed(String text) {
        float[] vector = new float[DIMENSIONS];
        String content = text == null ? "" : text.trim();
        if (content.isEmpty()) {
            vector[0] = 1.0f;
            return vector;
        }
        for (int i = 0; i < content.length(); i++) {
            addWeight(vector, String.valueOf(content.charAt(i)), 1.0f);
            if (i + 1 < content.length()) {
                addWeight(vector, content.substring(i, i + 2), 1.0f);
            }
        }
        // L2 归一化，避免零向量
        double norm = 0.0;
        for (float v : vector) {
            norm += v * v;
        }
        norm = Math.sqrt(norm);
        if (norm == 0.0) {
            vector[0] = 1.0f;
            return vector;
        }
        for (int i = 0; i < DIMENSIONS; i++) {
            vector[i] /= norm;
        }
        return vector;
    }

    private static void addWeight(float[] vector, String token, float weight) {
        int index = (token.hashCode() & 0x7fffffff) % DIMENSIONS;
        vector[index] += weight;
    }
}
