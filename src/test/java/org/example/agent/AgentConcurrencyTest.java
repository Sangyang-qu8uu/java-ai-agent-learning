package org.example.agent;

import org.example.agent.core.Agent;
import org.example.agent.memory.ChatMemory;
import org.example.agent.memory.SummaryMemory;
import org.example.agent.model.ModelMessage;
import org.example.client.RecordingModelClient;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 同一会话串行、不同会话并行
 * @since 2026/12/11
 */
public class AgentConcurrencyTest {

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

            assertTrue(
                    history.get(0).getContent().contains("第一个请求")
            );
            assertEquals("收到", history.get(1).getContent());

            assertTrue(
                    history.get(2).getContent().contains("第二个请求")
            );
            assertEquals("收到", history.get(3).getContent());

        } finally {
            // 防止测试异常时第一个线程一直阻塞
            releaseFirstRequest.countDown();
            executor.shutdownNow();
        }
    }

}
