package org.example.agent.model;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 模拟当前登录用户上下文
 * @since 2026/12/7
 */
public class UserContext {

    private final String currentUserId;

    public UserContext(String currentUserId) {
        if (currentUserId == null || currentUserId.isBlank()) {
            throw new IllegalArgumentException("当前用户ID不能为空");
        }

        this.currentUserId = currentUserId;
    }

    /**
     * 获取当前登录用户ID。
     *
     * @return 当前登录用户ID
     */
    public String getCurrentUserId() {
        return currentUserId;
    }
}
