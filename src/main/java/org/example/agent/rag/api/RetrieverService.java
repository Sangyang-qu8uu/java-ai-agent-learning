package org.example.agent.rag.api;

import org.example.agent.rag.retrieval.RetrievalRequest;
import org.example.agent.rag.retrieval.RetrievalResult;

import java.util.List;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 简单向量检索器
 * @since 2026/12/16
 */
public interface RetrieverService {

    /**
     * 根据用户问题检索相关 Chunk，并按照相似度降序排列
     *
     * @param request 检索条件
     * @return 排序后的检索结果
     */
    public List<RetrievalResult> retrieve(RetrievalRequest request);

    /**
     * 将检索结果转换为大模型使用的参考资料
     *
     * @param results 检索结果
     * @return 参考资料文本
     */
    public String buildContext(List<RetrievalResult> results);
}
