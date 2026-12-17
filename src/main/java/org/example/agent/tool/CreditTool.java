package org.example.agent.tool;

import org.example.agent.model.UserContext;
import org.springframework.stereotype.Component;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 模拟调用工具类
 * @since 2026/12/7
 */
@Component
public class CreditTool {

    public String queryCredit(String customerId) {
        // 实际项目中这里可以查询 MySQL
        return "客户" + customerId + "的授信额度为50万元";
    }

    /**
     * 查询客户授信额度，并进行用户权限校验。
     *
     * @param customerId 需要查询的客户编号
     * @param userContext 当前登录用户上下文
     * @return 授信查询结果
     */
    public String queryCredit(String customerId, UserContext userContext) {

        if (userContext == null) {
            throw new IllegalArgumentException("用户上下文不能为空");
        }

        // 从可信上下文获取当前登录用户，而不是使用模型传入的身份
        String currentUserId = userContext.getCurrentUserId();

        // 当前模拟规则：用户只能查询自己的授信额度
        if (!currentUserId.equals(customerId)) {
            throw new SecurityException("无权查询该客户的授信额度");
        }

        // todo 实际项目中这里可以查询 MySQL
        return "客户" + customerId + "的授信额度为50万元";
    }
}
