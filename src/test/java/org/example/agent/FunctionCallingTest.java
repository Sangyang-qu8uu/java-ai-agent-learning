package org.example.agent;

import org.example.agent.core.Agent;
import org.example.agent.memory.ChatMemory;
import org.example.agent.model.ModelClient;
import org.example.agent.model.ModelMessage;
import org.example.agent.model.client.DeepSeekModelClient;
import org.example.agent.model.client.QwenModelClient;
import org.example.agent.tool.CreditTool;
import org.example.agent.tool.ToolExecutor;
import org.example.client.RecordingModelClient;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description Function Calling 工具测试
 * @since 2026/12/7
 */
class FunctionCallingTest {

    /**
     * 测试工具类。
     */
    @Test
    void testCreditTool() {
        CreditTool creditTool = new CreditTool();
        System.out.println(creditTool.queryCredit("10001"));
    }

    /**
     * 测试 Agent 调用 DeepSeek 模型。
     */
    @Test
    public void testAgentChat() {

        // 选择具体模型客户端
        ModelClient modelClient = new QwenModelClient();

        // 将模型客户端注入 Agent
        Agent agent = new Agent(modelClient);

        // 执行用户请求
        agent.run("请介绍一下 Java AI Agent");
    }

    /**
     * 测试模型通过 Function Calling 查询客户授信额度。
     */
    @Test
    public void testQueryCredit() {

        // 创建 DeepSeek 模型客户端
        ModelClient modelClient = new DeepSeekModelClient();

        // 创建授信业务工具
        CreditTool creditTool = new CreditTool();

        // 创建工具执行器
        ToolExecutor toolExecutor = new ToolExecutor(creditTool);

        // 将模型和工具执行器注入 Agent
        Agent agent = new Agent(modelClient, toolExecutor);

        // 发起 Function Calling 测试
        String result = agent.run("请帮我查询客户10002的授信额度");

        System.out.println("最终回答：" + result);

        assertNotNull(result);
        assertFalse(result.isBlank());
    }


    /**
     * 测试连续对话 11 轮后，完整历史是否保留，
     * 同时验证最近 10 轮消息的获取功能。
     */
    @Test
    void testConversationMemoryWindow() {

        // 创建统一的记忆管理对象
        ChatMemory chatMemory = new ChatMemory();

        // 创建模型客户端
        ModelClient modelClient = new DeepSeekModelClient();

        // Agent 和测试共用同一个 ChatMemory
        Agent agent = new Agent(modelClient, null, chatMemory);

        String userId = "user001";
        String conversationId = "memory-test-001";

        // 连续执行 11 轮对话
        for (int i = 1; i <= 11; i++) {

            String result = agent.run(
                    userId,
                    conversationId,
                    "这是第 " + i + " 轮对话，请简单回复收到即可。"
            );

            assertNotNull(result);
            assertFalse(result.isBlank());
        }

        // 获取完整历史记录
        List<ModelMessage> history =
                chatMemory.getMessages(userId, conversationId);

        // 获取最近 10 轮记录
        List<ModelMessage> recentMessages =
                chatMemory.getRecentMessages(userId, conversationId, 10);

        // 验证完整历史保存了 11 轮，即 22 条消息
        assertEquals(22, history.size());

        // 验证最近 10 轮只有 20 条消息
        assertEquals(20, recentMessages.size());

        // 验证最近 10 轮从第 2 轮开始
        assertEquals("这是第 2 轮对话，请简单回复收到即可。",
                recentMessages.get(0).getContent());

        System.out.println("完整历史消息数量：" + history.size());
        System.out.println("最近10轮消息数量：" + recentMessages.size());
    }


    /**
     * 测试 Agent 实际发送给模型的历史消息数量。
     */
    @Test
    void testModelContextWindow() {

        ChatMemory chatMemory = new ChatMemory();

        // 使用模拟模型，不调用真实 API
        RecordingModelClient modelClient = new RecordingModelClient();

        Agent agent = new Agent(modelClient, null, chatMemory);

        String userId = "user001";
        String conversationId = "context-test-001";

        // 预先保存 11 轮历史对话
        List<ModelMessage> history = new ArrayList<>();

        for (int i = 1; i <= 11; i++) {
            history.add(ModelMessage.user("问题" + i));
            history.add(ModelMessage.assistant("回答" + i, null));
        }

        chatMemory.saveMessages(userId, conversationId, history);

        // 再发起一轮新对话
        agent.run(userId, conversationId, "这是新问题");

        // 如果之前没有摘要，oldSummary 就是 null,generateSummary() 可能会构造两条消息：
        assertEquals(2, modelClient.getMessageCounts().get(0));

        // 如果测试的是摘要前的历史数量，应该在调用 agent.run() 之前断言
        assertEquals(22,
                chatMemory.getMessages(userId, conversationId).size());
    }

}
