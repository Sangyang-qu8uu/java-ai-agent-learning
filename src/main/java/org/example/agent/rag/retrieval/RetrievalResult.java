package org.example.agent.rag.retrieval;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.example.agent.rag.chunk.Chunk;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description RAG 检索结果
 * @since 2026/12/16
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class RetrievalResult {

    /**
     * 检索到的 Chunk
     */
    private Chunk chunk;

    /**
     * Chunk 与用户问题的相似度分数
     */
    private double score;
}
