package com.zc.antifraud.config;

import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

import java.util.ArrayList;
import java.util.List;

/**
 * 基于字符哈希的兜底向量模型
 * <p>
 * 说明：DeepSeek 不提供向量（Embedding）接口，本类在没有配置真实向量模型时使用。
 * 基于字符做哈希向量，只能做粗略的字面匹配，保证相似度检索不报错；
 * 若要准确的语义检索，请配置 app.embedding=dashscope 并提供真实的 Embedding 模型。
 */
public class HashEmbeddingModel implements EmbeddingModel {

    private final int dimensions;

    public HashEmbeddingModel(int dimensions) {
        this.dimensions = dimensions;
    }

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

    /**
     * 基于字符（单字 + 相邻两字）哈希生成归一化向量
     */
    private float[] hashEmbed(String text) {
        float[] vector = new float[dimensions];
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
        for (int i = 0; i < dimensions; i++) {
            vector[i] /= norm;
        }
        return vector;
    }

    private void addWeight(float[] vector, String token, float weight) {
        int index = (token.hashCode() & 0x7fffffff) % dimensions;
        vector[index] += weight;
    }
}
