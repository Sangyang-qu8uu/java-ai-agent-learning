package org.example.agent.rag.vectorstore;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.agent.rag.chunk.Chunk;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 向量存储记录
 * @since 2026/12/15
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class VectorRecord {

    /**
     * 原始 Chunk
     */
    private Chunk chunk;

    /**
     * Chunk 对应的向量
     */
    private float[] vector;
}
