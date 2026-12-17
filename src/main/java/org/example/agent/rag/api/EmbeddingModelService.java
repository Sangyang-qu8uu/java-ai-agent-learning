
package org.example.agent.rag.api;

import java.util.List;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 文本向量化模型接口
 * @since 2026/12/17
 */
public interface EmbeddingModelService {

    /**
     * 将单条文本转换为向量
     *
     * @param text 原始文本
     * @return 文本对应的向量
     */
    float[] embed(String text);

    /**
     * 批量将文本转换为向量
     *
     * @param texts 原始文本列表
     * @return 与输入文本顺序对应的向量列表
     */
    List<float[]> embed(List<String> texts);
}
