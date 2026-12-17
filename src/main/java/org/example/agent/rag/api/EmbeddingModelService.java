package org.example.agent.rag.api;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 文本向量化模型接口
 * @since 2026/12/15
 */
public interface EmbeddingModelService {

    /**
     * 将文本转换为向量
     *
     * @param text 原始文本
     * @return 文本对应的向量
     */
    float[] embed(String text);

}
