package org.example.agent.rag.api;

import org.example.agent.rag.vectorstore.VectorRecord;

import java.util.List;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 向量存储接口
 * @since 2026/12/16
 */
public interface VectorStoreService {

    /**
     * 保存一条向量记录
     *
     * @param record 向量记录
     */
    void add(VectorRecord record);

    /**
     * 获取所有向量记录
     *
     * @return 向量记录列表
     */
    List<VectorRecord> getAll();
}
