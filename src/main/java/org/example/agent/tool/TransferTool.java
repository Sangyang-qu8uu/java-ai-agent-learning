
package org.example.agent.tool;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 模拟转账业务工具
 * @since 2026/12/7
 */
public class TransferTool {

    // 记录实际执行转账的次数，用于测试幂等性。
    private final AtomicInteger executeCount = new AtomicInteger(0);

    /**
     * 执行模拟转账。
     *
     * @param fromAccount 转出账户
     * @param toAccount 转入账户
     * @param amount 转账金额
     * @return 转账结果
     */
    public String transfer(String fromAccount, String toAccount, double amount) {

        if (fromAccount == null || fromAccount.isBlank()) {
            throw new IllegalArgumentException("转出账户不能为空");
        }

        if (toAccount == null || toAccount.isBlank()) {
            throw new IllegalArgumentException("转入账户不能为空");
        }

        if (fromAccount.equals(toAccount)) {
            throw new IllegalArgumentException("转出账户和转入账户不能相同");
        }

        if (amount <= 0 || Double.isNaN(amount) || Double.isInfinite(amount)) {
            throw new IllegalArgumentException("转账金额必须是有效的正数");
        }

        // 模拟实际转账业务执行。
        executeCount.incrementAndGet();

        return "转账成功，转出账户：" + fromAccount
                + "，转入账户：" + toAccount
                + "，金额：" + amount;
    }

    /**
     * 获取实际转账执行次数。
     *
     * @return 执行次数
     */
    public int getExecuteCount() {
        return executeCount.get();
    }
}
