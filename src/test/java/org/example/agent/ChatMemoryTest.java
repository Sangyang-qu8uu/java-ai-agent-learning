
package org.example.agent;

import org.example.agent.core.Agent;
import org.example.agent.memory.ChatMemory;
import org.example.agent.memory.ConversationService;
import org.example.agent.memory.SummaryMemory;
import org.example.agent.model.ModelClient;
import org.example.agent.model.ModelMessage;
import org.example.agent.model.client.QwenModelClient;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description Agent 聊天记忆和会话管理测试类
 * @since 2026/12/7
 */
public class ChatMemoryTest {

    @Test
    public void testChatMemory() {

        ModelClient modelClient = new QwenModelClient();

        // 创建统一的聊天记忆管理器
        ChatMemory chatMemory = new ChatMemory();
        SummaryMemory summaryMemory = new SummaryMemory();
        // 创建会话管理服务
        ConversationService conversationService =
                new ConversationService(chatMemory,summaryMemory);

        // Agent 和 ConversationService 共用同一个 ChatMemory
        Agent agent = new Agent(modelClient, null, chatMemory);

        String userId = "user001";

        // 创建新会话
        String conversationId =
                conversationService.createConversation();

        // 第一轮对话
        agent.run(userId, conversationId, "你好，我叫张三");

        // 第二轮对话
        agent.run(userId, conversationId, "我叫什么名字？");

        // 同时清除会话 A 的原始聊天记录和摘要
        conversationService.resetConversation(userId, conversationId);

        // 重置后再次提问
        agent.run(userId, conversationId, "我叫什么名字？");
    }

    /**
     * 多会话记忆隔离测试
     * 创建会话 A，告诉模型自己叫张三。
     * 创建会话 B，告诉模型自己叫李四。
     * 在会话 A 中询问自己的名字，应该回答张三。
     * 在会话 B 中询问自己的名字，应该回答李四。
     * 重置会话 A，再次询问名字，模型不应该再知道张三。
     *
     */
    @Test
    public void testConversationIsolation() {

        // 创建模型客户端
        ModelClient modelClient = new QwenModelClient();

        // 创建统一的聊天记忆管理器
        ChatMemory chatMemory = new ChatMemory();
        SummaryMemory summaryMemory = new SummaryMemory();

        // 创建会话管理服务
        ConversationService conversationService =
                new ConversationService(chatMemory,summaryMemory);

        // 创建 Agent，使用同一个 ChatMemory
        Agent agent = new Agent(modelClient, null, chatMemory,summaryMemory);

        String userId = "user001";

        // 创建两个不同的会话
        String conversationA = conversationService.createConversation();
        String conversationB = conversationService.createConversation();

        // 给会话 A 添加一份历史摘要
        summaryMemory.saveSummary(
                userId,
                conversationA,
                "用户之前告诉我们，他是一名 Java 开发工程师。"
        );
        System.out.println("========== 会话 A ==========");

        // 会话 A：告诉模型自己叫张三
        agent.run(userId, conversationA, "我叫张三，请记住我的名字");

        System.out.println("========== 会话 B ==========");

        // 会话 B：告诉模型自己叫李四
        agent.run(userId, conversationB, "我叫李四，请记住我的名字");

        System.out.println("========== 验证会话 A ==========");

        // 会话 A 应该记得张三
        agent.run(userId, conversationA, "我叫什么名字？");

        System.out.println("========== 验证会话 B ==========");

        // 会话 B 应该记得李四
        agent.run(userId, conversationB, "我叫什么名字？");

        System.out.println("========== 重置会话 A ==========");

        // 同时清除会话 A 的原始聊天记录和摘要
        conversationService.resetConversation(userId, conversationA);

        // 会话 A 已经没有之前的聊天记忆
        agent.run(userId, conversationA, "我叫什么名字？");

        System.out.println("========== 再次验证会话 B ==========");

        // 会话 B 不受会话 A 重置的影响
        agent.run(userId, conversationB, "我叫什么名字？");
        // 验证会话 B 的聊天记录仍然存在
        assertFalse(chatMemory.getMessages(userId, conversationB).isEmpty());
    }

    /**
     * 测试历史消息不足指定轮数时，返回全部消息。
     */
    @Test
    void shouldReturnAllMessagesWhenHistoryIsInsufficient() {
        ChatMemory chatMemory = new ChatMemory();

        List<ModelMessage> messages = new ArrayList<>();

        messages.add(ModelMessage.user("第一轮问题"));
        messages.add(ModelMessage.assistant("第一轮回答", null));

        chatMemory.saveMessages("user001", "conversationA", messages);

        List<ModelMessage> result =
                chatMemory.getRecentMessages("user001", "conversationA", 5);

        assertEquals(2, result.size());
    }

    /**
     * 测试历史消息超过指定轮数时，只返回最近 N 轮。
     */
    @Test
    void shouldReturnRecentMessagesOnly() {
        ChatMemory chatMemory = new ChatMemory();

        List<ModelMessage> messages = new ArrayList<>();

        // 模拟 10 轮完整对话
        for (int i = 1; i <= 10; i++) {
            messages.add(ModelMessage.user("问题" + i));
            messages.add(ModelMessage.assistant("回答" + i, null));
        }

        chatMemory.saveMessages("user001", "conversationA", messages);

        List<ModelMessage> result =
                chatMemory.getRecentMessages("user001", "conversationA", 5);

        assertEquals(10, result.size());
        assertEquals("问题6", result.get(0).getContent());
        assertEquals("回答10", result.get(9).getContent());
    }

    /**
     * 测试获取最近消息不会删除原始历史记录。
     */
    @Test
    void shouldNotModifyOriginalHistory() {
        ChatMemory chatMemory = new ChatMemory();

        List<ModelMessage> messages = new ArrayList<>();

        for (int i = 1; i <= 10; i++) {
            messages.add(ModelMessage.user("问题" + i));
            messages.add(ModelMessage.assistant("回答" + i, null));
        }

        chatMemory.saveMessages("user001", "conversationA", messages);

        // 获取最近 5 轮
        chatMemory.getRecentMessages("user001", "conversationA", 5);

        // 验证原始历史仍然有 20 条消息
        List<ModelMessage> history =
                chatMemory.getMessages("user001", "conversationA");

        assertEquals(20, history.size());
    }
}
