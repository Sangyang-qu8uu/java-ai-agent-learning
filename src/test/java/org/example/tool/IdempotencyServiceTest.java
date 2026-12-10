package org.example.tool;


import org.example.agent.tool.IdempotencyService;
import org.example.agent.tool.TransferTool;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 工具幂等性管理服务测试
 * @since 2026/12/7
 */
public class IdempotencyServiceTest {

    /**
     * 测试正常保存和查询幂等结果。
     */
    @Test
    public void testSaveAndGetResult() {

        IdempotencyService service = new IdempotencyService();

        service.saveResult("transfer-001", "转账成功");

        assertEquals(
                "转账成功",
                service.getResult("transfer-001")
        );
    }

    /**
     * 测试重复使用相同幂等键时，不覆盖第一次保存的结果。
     */
    @Test
    public void testDuplicateKeyDoesNotOverwriteResult() {

        IdempotencyService service = new IdempotencyService();

        service.saveResult("transfer-001", "第一次执行结果");

        service.saveResult("transfer-001", "第二次执行结果");

        assertEquals(
                "第一次执行结果",
                service.getResult("transfer-001")
        );
    }

    /**
     * 测试查询不存在的幂等键。
     */
    @Test
    public void testGetResultWhenKeyDoesNotExist() {

        IdempotencyService service = new IdempotencyService();

        assertNull(service.getResult("transfer-999"));
    }

    /**
     * 测试相同幂等键重复转账，只执行一次实际业务。
     */
    @Test
    public void testDuplicateTransferExecutesOnlyOnce() {

        IdempotencyService idempotencyService = new IdempotencyService();
        TransferTool transferTool = new TransferTool();

        // 第一次请求，执行实际转账。
        String firstResult = idempotencyService.executeOnce(
                "transfer-001",
                () -> transferTool.transfer("account-A", "account-B", 100)
        );

        // 第二次请求，使用相同幂等键。
        String secondResult = idempotencyService.executeOnce(
                "transfer-001",
                () -> transferTool.transfer("account-A", "account-B", 100)
        );

        // 两次请求应该返回相同结果。
        assertEquals(firstResult, secondResult);

        // 实际转账业务只能执行一次。
        assertEquals(1, transferTool.getExecuteCount());
    }

    /**
     * 测试不同幂等键对应不同业务请求。
     */
    @Test
    public void testDifferentKeysExecuteSeparately() {

        IdempotencyService idempotencyService = new IdempotencyService();
        TransferTool transferTool = new TransferTool();

        idempotencyService.executeOnce(
                "transfer-001",
                () -> transferTool.transfer("account-A", "account-B", 100)
        );

        idempotencyService.executeOnce(
                "transfer-002",
                () -> transferTool.transfer("account-A", "account-B", 200)
        );

        // 两个不同的幂等键，应该分别执行转账。
        assertEquals(2, transferTool.getExecuteCount());
    }

    /**
     * 测试多个线程同时使用相同幂等键，只执行一次转账。
     */
    @Test
    public void testConcurrentDuplicateTransferExecutesOnlyOnce()
            throws InterruptedException {

        IdempotencyService idempotencyService = new IdempotencyService();
        TransferTool transferTool = new TransferTool();

        int threadCount = 10;

        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(threadCount);

        for (int i = 0; i < threadCount; i++) {

            new Thread(() -> {
                try {
                    // 等待所有线程准备完成后同时发起请求。
                    startLatch.await();

                    idempotencyService.executeOnce(
                            "transfer-001",
                            () -> transferTool.transfer(
                                    "account-A",
                                    "account-B",
                                    100
                            )
                    );

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    finishLatch.countDown();
                }
            }).start();
        }

        // 释放所有线程。
        startLatch.countDown();

        // 等待所有线程执行完成。
        finishLatch.await();

        // 相同幂等键只能执行一次实际转账。
        assertEquals(1, transferTool.getExecuteCount());
    }
}
