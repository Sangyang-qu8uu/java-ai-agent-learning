package org.example.agent;

import org.example.agent.core.Agent;
import org.example.agent.exception.ModelCallException;
import org.example.agent.memory.ChatMemory;
import org.example.agent.memory.SummaryMemory;
import org.example.agent.model.ModelMessage;
import org.example.client.RecordingModelClient;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description Agent 自动摘要功能测试
 * @since 2026/12/7
 */
public class AgentTest {

    /**
     * 测试历史消息超过 10 轮时，Agent 自动生成摘要并裁剪旧消息。
     */
    @Test
    public void testAutomaticSummary() {

        // 1. 创建模拟模型客户端
        RecordingModelClient modelClient = new RecordingModelClient();

        // 2. 创建聊天记忆和摘要记忆
        ChatMemory chatMemory = new ChatMemory();
        SummaryMemory summaryMemory = new SummaryMemory();

        // 3. 创建 Agent
        Agent agent = new Agent(
                modelClient,
                null,
                chatMemory,
                summaryMemory
        );

        String userId = "user-001";
        String conversationId = "conversation-001";

        // 4. 模拟提前存在 11 轮历史对话
        List<ModelMessage> history = new ArrayList<>();

        for (int i = 1; i <= 11; i++) {
            history.add(ModelMessage.user("第 " + i + " 轮用户消息"));
            history.add(ModelMessage.assistant("第 " + i + " 轮助手回复", null));
        }

        chatMemory.saveMessages(userId, conversationId, history);

        // 5. 发起新一轮对话，触发自动摘要
        String result = agent.run(
                userId,
                conversationId,
                "请继续回答我的问题"
        );

        // 6. 验证模型调用了两次：一次生成摘要，一次正常对话
        assertEquals(2, modelClient.getMessageCounts().size());

        // 7. 验证摘要已经保存
        assertEquals(
                "收到",
                summaryMemory.getSummary(userId, conversationId)
        );

        // 8. 验证旧消息已经被裁剪
        List<ModelMessage> remainingMessages =
                chatMemory.getMessages(userId, conversationId);

        assertEquals(22, remainingMessages.size());

        // 第一条消息应该是原来的第 2 轮
        assertEquals("第 2 轮用户消息", remainingMessages.get(0).getContent());

        // 9. 验证本轮模型请求携带了历史摘要
        assertTrue(
                modelClient.getSystemPrompts().get(1).contains("收到")
        );

        // 10. 验证 Agent 正常返回
        assertEquals("收到", result);
    }

    @Test
    public void testSummaryFailureKeepsHistory() {

        final RecordingModelClient modelClient = new RecordingModelClient();
        final ChatMemory chatMemory = new ChatMemory();
        final SummaryMemory summaryMemory = new SummaryMemory();

        final Agent agent = new Agent(
                modelClient,
                null,
                chatMemory,
                summaryMemory
        );

        final String userId = "user-002";
        final String conversationId = "conversation-002";

        // 构造 11 轮历史对话
        final List<ModelMessage> history = new ArrayList<>();

        for (int i = 1; i <= 11; i++) {
            history.add(ModelMessage.user("第 " + i + " 轮用户消息"));
            history.add(ModelMessage.assistant("第 " + i + " 轮助手回复", null));
        }

        chatMemory.saveMessages(userId, conversationId, history);

        // 模拟模型调用失败
        modelClient.setFailOnChat(true);

        assertThrows(RuntimeException.class, () ->
                agent.run(userId, conversationId, "继续对话")
        );

        // 验证原始消息仍然完整
        final List<ModelMessage> remainingMessages =
                chatMemory.getMessages(userId, conversationId);

        assertEquals(22, remainingMessages.size());
        assertNull(summaryMemory.getSummary(userId, conversationId));
        assertEquals(1, modelClient.getMessageCounts().size());

        // 验证没有执行正常对话请求
        assertEquals(1, modelClient.getSystemPrompts().size());
    }


    /**
     * 第一个请求尚未完成时，第二个请求不能进入模型调用。
     * @throws Exception
     */
    @Test
    public void testSameConversationSerialExecution() throws Exception {

        final RecordingModelClient modelClient = new RecordingModelClient();
        final ChatMemory chatMemory = new ChatMemory();

        final Agent agent = new Agent(
                modelClient,
                null,
                chatMemory,
                new SummaryMemory()
        );

        // 使用两个线程模拟同一会话的并发请求
        final ExecutorService executor = Executors.newFixedThreadPool(2);

        // 控制第一个请求进入模型调用
        final CountDownLatch firstRequestEntered = new CountDownLatch(1);

        // 控制第一个请求何时允许继续执行
        final CountDownLatch releaseFirstRequest = new CountDownLatch(1);

        // 第二个请求真正进入模型调用时触发
        final CountDownLatch secondRequestEntered = new CountDownLatch(1);

        // 记录模型调用顺序
        final AtomicInteger invocationCount = new AtomicInteger(0);

        try {
            modelClient.setOnChat(() -> {
                int invocation = invocationCount.incrementAndGet();

                if (invocation == 1) {
                    firstRequestEntered.countDown();

                    try {
                        releaseFirstRequest.await();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException(e);
                    }
                } else if (invocation == 2) {
                    secondRequestEntered.countDown();
                }
            });

            // 第一个请求开始执行
            final Future<String> first = executor.submit(() ->
                    agent.run("user-001", "conversation-001", "第一个请求")
            );

            // 等待第一个请求进入模型调用
            assertTrue(firstRequestEntered.await(3, TimeUnit.SECONDS));

            // 第二个请求开始执行
            final CountDownLatch secondTaskStarted = new CountDownLatch(1);

            final Future<String> second = executor.submit(() -> {
                secondTaskStarted.countDown();

                return agent.run(
                        "user-001",
                        "conversation-001",
                        "第二个请求"
                );
            });

            assertTrue(secondTaskStarted.await(3, TimeUnit.SECONDS));

            // 第一个请求仍然被阻塞，第二个请求不应该进入模型调用
            assertFalse(secondRequestEntered.await(300, TimeUnit.MILLISECONDS));

            // 释放第一个请求
            releaseFirstRequest.countDown();

            // 等待两个请求执行完成
            assertNotNull(first.get(5, TimeUnit.SECONDS));
            assertNotNull(second.get(5, TimeUnit.SECONDS));

            // 验证两个请求都调用了模型
            assertEquals(2, modelClient.getChatCount());

            // 验证两个请求的历史消息都被保留
            final List<ModelMessage> history =
                    chatMemory.getMessages("user-001", "conversation-001");

            assertEquals(4, history.size());

            assertEquals("第一个请求", history.get(0).getContent());
            assertEquals("收到", history.get(1).getContent());

            assertEquals("第二个请求", history.get(2).getContent());
            assertEquals("收到", history.get(3).getContent());

        } finally {
            // 防止测试异常时第一个线程一直阻塞
            releaseFirstRequest.countDown();
            executor.shutdownNow();
        }
    }

    /**
     * 不同会话可以并行执行
     * @throws Exception
     */
    @Test
    public void testDifferentConversationParallelExecution() throws Exception {

        final RecordingModelClient modelClient = new RecordingModelClient();
        final ChatMemory chatMemory = new ChatMemory();

        final Agent agent = new Agent(
                modelClient,
                null,
                chatMemory,
                new SummaryMemory()
        );

        // 创建两个线程，分别执行不同会话
        final ExecutorService executor = Executors.newFixedThreadPool(2);

        // 两个请求都进入模型调用后，计数变成 0
        final CountDownLatch bothRequestsEntered = new CountDownLatch(2);

        // 控制两个请求什么时候继续执行
        final CountDownLatch releaseRequests = new CountDownLatch(1);

        try {
            modelClient.setOnChat(() -> {
                // 通知主线程：当前请求已经进入模型调用
                bothRequestsEntered.countDown();

                try {
                    // 暂停当前请求，等待主线程释放
                    releaseRequests.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException(e);
                }
            });

            // 第一个会话
            final Future<String> first = executor.submit(() ->
                    agent.run(
                            "user-001",
                            "conversation-001",
                            "第一个会话的请求"
                    )
            );

            // 第二个会话
            final Future<String> second = executor.submit(() ->
                    agent.run(
                            "user-001",
                            "conversation-002",
                            "第二个会话的请求"
                    )
            );

            // 等待两个请求都进入模型调用
            assertTrue(
                    bothRequestsEntered.await(3, TimeUnit.SECONDS),
                    "不同会话应该可以同时进入模型调用"
            );

            // 释放两个请求
            releaseRequests.countDown();

            // 等待两个请求执行完成
            assertNotNull(first.get(5, TimeUnit.SECONDS));
            assertNotNull(second.get(5, TimeUnit.SECONDS));

            // 验证两个请求都调用了模型
            assertEquals(2, modelClient.getChatCount());

            // 验证两个会话的消息相互隔离
            final List<ModelMessage> firstHistory =
                    chatMemory.getMessages("user-001", "conversation-001");

            final List<ModelMessage> secondHistory =
                    chatMemory.getMessages("user-001", "conversation-002");

            assertEquals(2, firstHistory.size());
            assertEquals(2, secondHistory.size());

            assertEquals("第一个会话的请求",
                    firstHistory.get(0).getContent());

            assertEquals("第二个会话的请求",
                    secondHistory.get(0).getContent());

        } finally {
            // 防止测试失败时线程一直阻塞
            releaseRequests.countDown();
            executor.shutdownNow();
        }
    }


    /**
     * 测试模型前两次调用失败，第三次调用成功时，
     * Agent 能够正确重试并返回结果。
     */
    @Test
    void testModelRetrySucceedsOnThirdAttempt() {

        // 创建模拟模型客户端
        final RecordingModelClient modelClient = new RecordingModelClient();

        // 设置前两次模型调用失败，第三次成功
        modelClient.setFailuresBeforeSuccess(2);

        // 创建 Agent
        final Agent agent = new Agent(modelClient);

        // 执行 Agent
        final String result = agent.run("你好");

        // 验证最终返回结果
        assertEquals("收到", result);

        // 验证模型实际调用了三次
        assertEquals(3, modelClient.getChatCount());
    }


    /**
     * 测试模型连续失败四次后，Agent 停止重试并抛出异常。
     */
    @Test
    void testModelRetryExhausted() {

        // 创建模拟模型客户端
        final RecordingModelClient modelClient = new RecordingModelClient();

        // 设置连续失败四次
        modelClient.setFailuresBeforeSuccess(4);

        // 创建 Agent
        final Agent agent = new Agent(modelClient);

        // 验证 Agent 最终抛出模型调用异常
        assertThrows(
                ModelCallException.class,
                () -> agent.run("你好")
        );

        // 首次调用 + 三次额外重试 = 四次
        assertEquals(4, modelClient.getChatCount());
    }

}
