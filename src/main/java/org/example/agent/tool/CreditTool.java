package org.example.agent.tool;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 模拟调用工具类
 * @since 2026/12/7
 */
public class CreditTool {

    public String queryCredit(String customerId) {
        // 实际项目中这里可以查询 MySQL
        return "客户" + customerId + "的授信额度为50万元";
    }
}
