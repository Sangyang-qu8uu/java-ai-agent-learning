package org.example.agent;

import org.example.agent.core.Agent;
import org.example.agent.memory.ChatMemory;
import org.example.agent.memory.ConversationService;
import org.example.agent.memory.SummaryMemory;
import org.example.agent.model.ModelMessage;
import org.example.client.RecordingModelClient;
import org.junit.jupiter.api.Test;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 对话摘要记忆管理类测试
 * @since 2026/12/7
 */
class SummaryMemoryTest {

    @Test
    void testSaveAndGetSummary() {
        SummaryMemory summaryMemory = new SummaryMemory();

        // 保存摘要
        summaryMemory.saveSummary("user001", "conv001", "用户正在学习 Java");

        // 验证能够读取摘要
        assertEquals("用户正在学习 Java",
                summaryMemory.getSummary("user001", "conv001"));
    }

    @Test
    void testDifferentConversationsAreIsolated() {
        SummaryMemory summaryMemory = new SummaryMemory();

        // 同一个用户创建两个不同会话
        summaryMemory.saveSummary("user001", "conv001", "学习 Java");
        summaryMemory.saveSummary("user001", "conv002", "学习 Redis");

        assertEquals("学习 Java",
                summaryMemory.getSummary("user001", "conv001"));

        assertEquals("学习 Redis",
                summaryMemory.getSummary("user001", "conv002"));
    }

    @Test
    void testDifferentUsersAreIsolated() {
        SummaryMemory summaryMemory = new SummaryMemory();

        // 两个用户使用相同的会话 ID
        summaryMemory.saveSummary("user001", "conv001", "学习 Java");
        summaryMemory.saveSummary("user002", "conv001", "学习 MySQL");

        assertEquals("学习 Java",
                summaryMemory.getSummary("user001", "conv001"));

        assertEquals("学习 MySQL",
                summaryMemory.getSummary("user002", "conv001"));
    }


    /**
     * 测试清除指定会话的摘要。
     */
    @Test
    void testClearSummary() {
        SummaryMemory summaryMemory = new SummaryMemory();

        // 创建两个会话，并分别保存摘要
        summaryMemory.saveSummary("user001", "conv001", "学习 Java");
        summaryMemory.saveSummary("user001", "conv002", "学习 Redis");

        // 清除 conv001 的摘要
        summaryMemory.clearSummary("user001", "conv001");

        // 验证 conv001 的摘要已经清除
        assertNull(summaryMemory.getSummary("user001", "conv001"));

        // 验证 conv002 的摘要不受影响
        assertEquals("学习 Redis",
                summaryMemory.getSummary("user001", "conv002"));
    }

    @Test
    void testResetConversation() {
        ChatMemory chatMemory = new ChatMemory();
        SummaryMemory summaryMemory = new SummaryMemory();

        ConversationService conversationService =
                new ConversationService(chatMemory, summaryMemory);

        String userId = "user001";
        String conversationId = "conv001";

        // 分别准备原始聊天记录和摘要
        chatMemory.saveMessages(userId, conversationId,
                Collections.singletonList(ModelMessage.user("我叫张三")));

        summaryMemory.saveSummary(userId, conversationId, "用户叫张三");

        // 重置会话
        conversationService.resetConversation(userId, conversationId);

        // 验证两种记忆都已清理
        assertTrue(chatMemory.getMessages(userId, conversationId).isEmpty());
        assertNull(summaryMemory.getSummary(userId, conversationId));
    }

    @Test
    public void testSummaryInjection() {

        RecordingModelClient modelClient = new RecordingModelClient();

        ChatMemory chatMemory = new ChatMemory();
        SummaryMemory summaryMemory = new SummaryMemory();

        // Agent 和测试使用同一份记忆对象
        Agent agent = new Agent(
                modelClient,
                null,
                chatMemory,
                summaryMemory
        );

        String userId = "user001";
        String conversationId = "conversation001";

        String summary = "用户是一名 Java 开发工程师，正在学习 AI Agent。";

        // 预先保存摘要
        summaryMemory.saveSummary(userId, conversationId, summary);

        // 发起一次对话
        agent.run(userId, conversationId, "你好");

        // 获取 Agent 实际传给模型的 System Prompt
        String systemPrompt = modelClient.getSystemPrompts().get(0);

        System.out.println("模型收到的 System Prompt：");
        System.out.println(systemPrompt);

        // 验证摘要确实进入了模型请求
        assertTrue(systemPrompt.contains(summary));
    }
}
