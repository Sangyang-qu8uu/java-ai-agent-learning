package org.example.agent.memory;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 对话摘要记忆管理类，负责保存和读取不同用户、不同会话的摘要
 * @since 2026/12/7
 */
@Component
public class SummaryMemory {

    /**
     * 第一层 Key：userId
     * 第二层 Key：conversationId
     * Value：当前会话的摘要
     */
    private final ConcurrentHashMap<String, ConcurrentHashMap<String, String>> summaries =
            new ConcurrentHashMap<>();

    /**
     * 保存指定会话的摘要。
     *
     * @param userId 用户 ID
     * @param conversationId 会话 ID
     * @param summary 对话摘要
     */
    public void saveSummary(String userId, String conversationId, String summary) {
        ConcurrentHashMap<String, String> userSummaries =
                summaries.computeIfAbsent(userId, key -> new ConcurrentHashMap<>());

        userSummaries.put(conversationId, summary);
    }

    /**
     * 获取指定会话的摘要。
     *
     * @param userId 用户 ID
     * @param conversationId 会话 ID
     * @return 对话摘要，不存在时返回 null
     */
    public String getSummary(String userId, String conversationId) {
        ConcurrentHashMap<String, String> userSummaries = summaries.get(userId);

        if (userSummaries == null) {
            return null;
        }

        return userSummaries.get(conversationId);
    }

    /**
     * 清除指定会话的摘要。
     *
     * @param userId 用户 ID
     * @param conversationId 会话 ID
     */
    public void clearSummary(String userId, String conversationId) {
        ConcurrentHashMap<String, String> userSummaries = summaries.get(userId);

        if (userSummaries != null) {
            userSummaries.remove(conversationId);

            // 如果该用户已经没有任何摘要，则移除用户节点
            if (userSummaries.isEmpty()) {
                summaries.remove(userId, userSummaries);
            }
        }
    }
}
