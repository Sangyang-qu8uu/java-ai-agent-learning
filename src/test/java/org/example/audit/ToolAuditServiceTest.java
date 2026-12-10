package org.example.audit;


import org.example.agent.audit.ToolAuditService;
import org.example.agent.model.ToolAuditRecord;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.*;


/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 工具执行审计服务测试
 * @since 2026/12/7
 */
public class ToolAuditServiceTest {

    /**
     * 测试根据用户 ID 查询审计记录，确保不同用户的数据相互隔离。
     */
    @Test
    public void testGetByUserId() {

        ToolAuditService auditService = new ToolAuditService();

        // 创建用户 A 的审计记录。
        ToolAuditRecord recordA = new ToolAuditRecord(
                "user-A",
                "queryCredit",
                "call-001",
                "SUCCESS",
                LocalDateTime.now(),
                LocalDateTime.now(),
                null
        );

        // 创建用户 B 的审计记录。
        ToolAuditRecord recordB = new ToolAuditRecord(
                "user-B",
                "queryCredit",
                "call-002",
                "SUCCESS",
                LocalDateTime.now(),
                LocalDateTime.now(),
                null
        );

        // 保存两条审计记录。
        auditService.save(recordA);
        auditService.save(recordB);

        // 查询用户 A 的审计记录。
        List<ToolAuditRecord> userARecords =
                auditService.getByUserId("user-A");

        // 验证用户 A 只能查询到自己的记录。
        assertEquals(1, userARecords.size());
        assertEquals("call-001", userARecords.get(0).getToolCallId());

        // 查询用户 B 的审计记录。
        List<ToolAuditRecord> userBRecords =
                auditService.getByUserId("user-B");

        // 验证用户 B 只能查询到自己的记录。
        assertEquals(1, userBRecords.size());
        assertEquals("call-002", userBRecords.get(0).getToolCallId());
    }

    /**
     * 测试查询不存在审计记录的用户。
     */
    @Test
    public void testGetByUserIdWhenNoRecords() {

        // 创建一个没有任何审计记录的服务。
        ToolAuditService auditService = new ToolAuditService();

        // 查询不存在的用户。
        List<ToolAuditRecord> records =
                auditService.getByUserId("user-999");

        // 验证返回结果不是 null。
        assertNotNull(records);

        // 验证返回的是空集合。
        assertTrue(records.isEmpty());
    }

    /**
     * 测试不允许使用 null 用户 ID 查询审计记录。
     */
    @Test
    public void testGetByUserIdWithNull() {

        // 创建审计服务。
        ToolAuditService auditService = new ToolAuditService();

        // 验证使用 null 查询时抛出参数异常。
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> auditService.getByUserId(null)
        );

        // 验证异常提示。
        assertEquals("用户 ID 不能为空", exception.getMessage());
    }

    /**
     * 测试匿名审计记录不会影响正常用户的记录查询。
     */
    @Test
    public void testAnonymousRecordDoesNotAffectUserQuery() {

        ToolAuditService auditService = new ToolAuditService();

        // 创建匿名审计记录。
        ToolAuditRecord anonymousRecord = new ToolAuditRecord(
                null,
                "queryCredit",
                "call-anonymous",
                "SUCCESS",
                LocalDateTime.now(),
                LocalDateTime.now(),
                null
        );

        // 创建正常用户的审计记录。
        ToolAuditRecord userRecord = new ToolAuditRecord(
                "user-001",
                "queryCredit",
                "call-user",
                "SUCCESS",
                LocalDateTime.now(),
                LocalDateTime.now(),
                null
        );

        // 保存两条记录。
        auditService.save(anonymousRecord);
        auditService.save(userRecord);

        // 查询正常用户的审计记录。
        List<ToolAuditRecord> records =
                auditService.getByUserId("user-001");

        // 只能查询到正常用户自己的记录。
        assertEquals(1, records.size());
        assertEquals("call-user", records.get(0).getToolCallId());
    }

    /**
     * 测试多个线程同时保存审计记录时，是否会发生数据丢失。
     */
    @Test
    public void testConcurrentSave() throws InterruptedException {

        // 创建审计服务。
        ToolAuditService auditService = new ToolAuditService();

        // 设置线程数量。
        int threadCount = 10;

        // 每个线程保存的记录数量。
        int recordsPerThread = 100;

        // 使用 CountDownLatch 等待所有线程执行完成。
        CountDownLatch latch = new CountDownLatch(threadCount);

        // 创建多个线程，同时执行审计记录保存。
        for (int i = 0; i < threadCount; i++) {

            final int threadIndex = i;

            new Thread(() -> {
                try {
                    for (int j = 0; j < recordsPerThread; j++) {

                        ToolAuditRecord record = new ToolAuditRecord(
                                "user-" + threadIndex,
                                "queryCredit",
                                "call-" + threadIndex + "-" + j,
                                "SUCCESS",
                                LocalDateTime.now(),
                                LocalDateTime.now(),
                                null
                        );

                        auditService.save(record);
                    }
                } finally {
                    // 当前线程执行完成，计数减一。
                    latch.countDown();
                }
            }).start();
        }

        // 等待所有线程完成。
        latch.await();

        // 验证最终保存的记录总数。
        assertEquals(
                threadCount * recordsPerThread,
                auditService.getAll().size()
        );
    }
}
