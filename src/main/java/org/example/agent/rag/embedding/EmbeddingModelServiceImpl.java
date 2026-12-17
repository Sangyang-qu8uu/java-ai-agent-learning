
package org.example.agent.rag.embedding;

import org.example.agent.rag.api.EmbeddingModelService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Random;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 简单模拟文本向量化模型
 * @since 2026/12/15
 */
@Service("simpleEmbeddingModel")
public class EmbeddingModelServiceImpl implements EmbeddingModelService {

    /**
     * 模拟向量维度
     */
    private static final int DIMENSION = 5;

    /**
     * 将文本转换为模拟向量
     *
     * @param text 原始文本
     * @return 文本对应的向量
     */
    @Override
    public float[] embed(String text) {

        // 创建指定维度的向量
        float[] vector = new float[DIMENSION];

        // 使用文本的哈希值作为随机数种子
        Random random = new Random(text.hashCode());

        // 生成模拟向量
        for (int i = 0; i < DIMENSION; i++) {
            vector[i] = random.nextFloat();
        }

        return vector;
    }

    @Override
    public List<float[]> embed(List<String> texts) {
        return List.of();
    }
}
