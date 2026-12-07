package org.example.agent.memory;

import java.util.UUID;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 会话管理服务，负责创建和重置聊天会话
 * @since 2026/12/7
 */
public class ConversationService {

    private final ChatMemory chatMemory;
    private final SummaryMemory summaryMemory;

    /**
     * 构造会话管理服务。
     *
     * @param chatMemory 聊天记忆管理器
     */
    public ConversationService(ChatMemory chatMemory, SummaryMemory summaryMemory) {
        this.chatMemory = chatMemory;
        this.summaryMemory = summaryMemory;
    }

    /**
     * 创建一个新的会话 ID。
     *
     * @return 新会话 ID
     */
    public String createConversation() {
        // 使用 UUID 保证会话 ID 的唯一性
        return UUID.randomUUID().toString();
    }

    /**
     * 重置会话，同时清理原始聊天记录和摘要。
     *
     * @param userId 用户 ID
     * @param conversationId 会话 ID
     */
    public void resetConversation(String userId, String conversationId) {
        chatMemory.clear(userId, conversationId);
        summaryMemory.clearSummary(userId, conversationId);
    }
}
