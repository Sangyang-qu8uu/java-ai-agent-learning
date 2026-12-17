package org.example.agent.rag.vectorstore;

import org.example.agent.rag.api.VectorStoreService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 基于内存的向量存储实现
 * @since 2026/12/15
 */
@Service
public class VectorStoreImpl implements VectorStoreService {

    /**
     * 保存向量记录的集合
     */
    private final List<VectorRecord> records = new ArrayList<>();

    @Override
    public void add(VectorRecord record) {
        // 将向量记录保存到集合中
        records.add(record);
    }

    @Override
    public List<VectorRecord> getAll() {
        // 返回所有已保存的向量记录
        return records;
    }
}
