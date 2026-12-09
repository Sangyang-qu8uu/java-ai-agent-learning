
package org.example.agent;

import org.example.agent.core.Agent;
import org.example.agent.memory.ChatMemory;
import org.example.agent.memory.ConversationService;
import org.example.agent.memory.SummaryMemory;
import org.example.agent.model.ModelClient;
import org.example.agent.model.ModelMessage;
import org.example.agent.model.ToolCall;
import org.example.agent.model.client.DeepSeekModelClient;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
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

    private static final Logger log = LoggerFactory.getLogger(ChatMemoryTest.class);

    @Test
    public void testChatMemory() {

        ModelClient modelClient = new DeepSeekModelClient();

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
        ModelClient modelClient = new DeepSeekModelClient();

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
        log.info("========== 会话 A ==========");

        // 会话 A：告诉模型自己叫张三
        agent.run(userId, conversationA, "我叫张三，请记住我的名字");

        log.info("========== 会话 B ==========");

        // 会话 B：告诉模型自己叫李四
        agent.run(userId, conversationB, "我叫李四，请记住我的名字");

        log.info("========== 验证会话 A ==========");

        // 会话 A 应该记得张三
        agent.run(userId, conversationA, "我叫什么名字？");

        log.info("========== 验证会话 B ==========");

        // 会话 B 应该记得李四
        agent.run(userId, conversationB, "我叫什么名字？");

        log.info("========== 重置会话 A ==========");

        // 同时清除会话 A 的原始聊天记录和摘要
        conversationService.resetConversation(userId, conversationA);

        // 会话 A 已经没有之前的聊天记忆
        agent.run(userId, conversationA, "我叫什么名字？");

        log.info("========== 再次验证会话 B ==========");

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


    @Test
    public void testRecentMessagesWithToolCalls() {

        final ChatMemory chatMemory = new ChatMemory();

        final String userId = "user-001";
        final String conversationId = "conversation-001";

        final List<ModelMessage> history = new ArrayList<>();

        // 第一轮：普通对话
        history.add(ModelMessage.user("第一轮问题"));
        history.add(ModelMessage.assistant("第一轮回答", null));

        // 第二轮：包含工具调用
        history.add(ModelMessage.user("查询订单"));
        history.add(ModelMessage.assistant(
                null,
                Arrays.asList(new ToolCall("call-001", "queryOrder", "{}"))
        ));
        history.add(ModelMessage.tool("call-001", "订单查询成功"));
        history.add(ModelMessage.assistant("订单已经发货", null));

        // 第三轮：普通对话
        history.add(ModelMessage.user("第三轮问题"));
        history.add(ModelMessage.assistant("第三轮回答", null));

        chatMemory.saveMessages(userId, conversationId, history);

        // 只保留最近两轮
        final List<ModelMessage> recentMessages =
                chatMemory.getRecentMessages(userId, conversationId, 2);

        assertEquals(6, recentMessages.size());

        // 第一轮应该被排除
        assertEquals("查询订单", recentMessages.get(0).getContent());

        // 工具调用链必须完整保留
        assertEquals("assistant", recentMessages.get(1).getRole());
        assertEquals("tool", recentMessages.get(2).getRole());
        assertEquals("assistant", recentMessages.get(3).getRole());

        // 第三轮也应该保留
        assertEquals("第三轮问题", recentMessages.get(4).getContent());
    }

    @Test
    public void testIncompleteRoundIsPreserved() {

        final ChatMemory chatMemory = new ChatMemory();

        final String userId = "user-003";
        final String conversationId = "conversation-003";

        final List<ModelMessage> history = new ArrayList<>();

        // 第一轮：完整普通对话
        history.add(ModelMessage.user("第一轮问题"));
        history.add(ModelMessage.assistant("第一轮回答", null));

        // 第二轮：完整普通对话
        history.add(ModelMessage.user("第二轮问题"));
        history.add(ModelMessage.assistant("第二轮回答", null));

        // 第三轮：工具调用尚未完成
        history.add(ModelMessage.user("查询订单"));
        history.add(ModelMessage.assistant(
                null,
                Arrays.asList(new ToolCall("call-001", "queryOrder", "{}"))
        ));
        history.add(ModelMessage.tool("call-001", "订单查询结果"));

        chatMemory.saveMessages(userId, conversationId, history);

        // 1. 最近保留一轮完整对话，同时保留未完成的第三轮
        final List<ModelMessage> recentMessages =
                chatMemory.getRecentMessages(userId, conversationId, 1);

        // 第二轮 2 条 + 第三轮 3 条
        assertEquals(5, recentMessages.size());

        // 验证第二轮完整保留
        assertEquals("第二轮问题", recentMessages.get(0).getContent());
        assertEquals("第二轮回答", recentMessages.get(1).getContent());

        // 验证第三轮工具调用链完整保留
        assertEquals("查询订单", recentMessages.get(2).getContent());
        assertEquals("assistant", recentMessages.get(3).getRole());
        assertEquals("tool", recentMessages.get(4).getRole());

        // 2. 获取需要生成摘要的旧消息，只能获取第一轮完整对话
        final List<ModelMessage> oldMessages =
                chatMemory.getOldMessages(userId, conversationId, 1);

        assertEquals(2, oldMessages.size());
        assertEquals("第一轮问题", oldMessages.get(0).getContent());
        assertEquals("第一轮回答", oldMessages.get(1).getContent());

        // 验证未完成的第三轮没有被纳入摘要
        assertFalse(oldMessages.stream()
                .anyMatch(message -> "查询订单".equals(message.getContent())));
    }


}
