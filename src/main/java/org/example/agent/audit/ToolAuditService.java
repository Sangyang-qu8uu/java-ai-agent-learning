package org.example.agent.audit;

import org.example.agent.model.ToolAuditRecord;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 工具执行审计服务
 * @since 2026/12/7
 */
@Component
public class ToolAuditService {

    /**
     * 暂时使用内存集合模拟审计记录存储。
     * 使用 synchronizedList 保证基本的并发安全。
     */
    private final List<ToolAuditRecord> records = Collections.synchronizedList(new ArrayList<>());

    /**
     * 保存一条工具执行审计记录。
     *
     * @param record 工具执行审计记录
     */
    public void save(ToolAuditRecord record) {
        if (record == null) {
            throw new IllegalArgumentException("审计记录不能为空");
        }

        records.add(record);
    }

    /**
     * 获取所有审计记录。
     *
     * @return 审计记录列表副本
     */
    public List<ToolAuditRecord> getAll() {
        synchronized (records) {
            return new ArrayList<>(records);
        }
    }

    /**
     * 根据用户 ID 查询审计记录。
     *
     * @param userId 用户 ID
     * @return 当前用户的审计记录
     */
    public List<ToolAuditRecord> getByUserId(String userId) {

        // 不允许使用 null 查询匿名审计记录。
        if (userId == null) {
            throw new IllegalArgumentException("用户 ID 不能为空");
        }

        synchronized (records) {
            List<ToolAuditRecord> result = new ArrayList<>();

            for (ToolAuditRecord record : records) {

                // 由非空的 userId 调用 equals，避免空指针异常。
                if (userId.equals(record.getUserId())) {
                    result.add(record);
                }
            }

            return result;
        }
    }
}
