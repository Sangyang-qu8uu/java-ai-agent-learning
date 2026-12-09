package org.example.agent;

import org.example.agent.audit.ToolAuditService;
import org.example.agent.core.Agent;
import org.example.agent.exception.ModelCallException;
import org.example.agent.memory.ChatMemory;
import org.example.agent.memory.SummaryMemory;
import org.example.agent.model.*;
import org.example.agent.tool.CreditTool;
import org.example.agent.tool.ToolExecutor;
import org.example.client.RecordingModelClient;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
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
    /**
     * 模拟按照指定顺序返回模型响应的客户端。
     */
    private static class SequenceModelClient implements ModelClient {

        private final List<ModelResponse> responses;
        private final AtomicInteger chatCount = new AtomicInteger(0);

        public SequenceModelClient(List<ModelResponse> responses) {
            this.responses = responses;
        }

        @Override
        public ModelResponse chat(ModelRequest request) {
            // 获取当前模型请求对应的响应下标
            int index = chatCount.getAndIncrement();

            if (index >= responses.size()) {
                throw new IllegalStateException("没有更多模拟模型响应");
            }

            return responses.get(index);
        }

        @Override
        public String getModelName() {
            return "sequence-model";
        }

        public int getChatCount() {
            return chatCount.get();
        }
    }

    /**
     * 统计工具实际执行次数的测试执行器。
     */
    private static class CountingToolExecutor extends ToolExecutor {

        private final AtomicInteger executeCount = new AtomicInteger(0);

        public CountingToolExecutor() {
            super(new CreditTool());
        }

        @Override
        public String execute(ToolCall toolCall, UserContext userContext) {
            // 每次真正进入工具执行方法时，记录一次
            executeCount.incrementAndGet();

            return "模拟工具执行成功";
        }

        public int getExecuteCount() {
            return executeCount.get();
        }
    }

    /**
     * 测试单轮工具调用数量超过限制时，Agent 拒绝执行整批工具。
     */
    @Test
    public void testSingleRoundToolCallLimit() {

        // 1. 模拟模型一次性返回 4 个工具调用
        List<ToolCall> toolCalls = List.of(
                new ToolCall("call-1", "queryCredit", "{\"customerId\":\"user-001\"}"),
                new ToolCall("call-2", "queryCredit", "{\"customerId\":\"user-001\"}"),
                new ToolCall("call-3", "queryCredit", "{\"customerId\":\"user-001\"}"),
                new ToolCall("call-4", "queryCredit", "{\"customerId\":\"user-001\"}")
        );

        // 2. 创建模型模拟客户端
        SequenceModelClient modelClient = new SequenceModelClient(
                List.of(new ModelResponse(null, toolCalls))
        );

        // 3. 创建工具执行器
        CountingToolExecutor toolExecutor = new CountingToolExecutor();

        // 4. 创建 Agent
        Agent agent = new Agent(
                modelClient,
                toolExecutor,
                new ChatMemory(),
                new SummaryMemory()
        );

        // 5. 执行 Agent，预期因为单轮工具数量超限而抛出异常
        assertThrows(
                IllegalStateException.class,
                () -> agent.run("user-001", "conversation-001", "查询我的授信额度")
        );

        // 6. 验证模型只调用了一次
        assertEquals(1, modelClient.getChatCount());

        // 7. 验证工具一次都没有执行
        assertEquals(0, toolExecutor.getExecuteCount());
    }

    /**
     * 测试单次 Agent 任务累计工具调用数量超过限制时，拒绝执行整批工具。
     */
    @Test
    public void testTotalToolCallLimit() {

        // 构造前三轮各 3 个工具，第四轮 2 个工具
        List<ModelResponse> responses = List.of(
                new ModelResponse(null, createToolCalls(3)),
                new ModelResponse(null, createToolCalls(3)),
                new ModelResponse(null, createToolCalls(3)),
                new ModelResponse(null, createToolCalls(2))
        );

        SequenceModelClient modelClient = new SequenceModelClient(responses);
        CountingToolExecutor toolExecutor = new CountingToolExecutor();

        Agent agent = new Agent(
                modelClient,
                toolExecutor,
                new ChatMemory(),
                new SummaryMemory()
        );

        assertThrows(
                IllegalStateException.class,
                () -> agent.run("user-001", "conversation-001", "执行多轮工具调用")
        );

        // 前三轮各执行 3 次，第四轮整批拒绝
        assertEquals(9, toolExecutor.getExecuteCount());

        // 第四轮检查超限后，不会再请求模型
        assertEquals(4, modelClient.getChatCount());
    }

    /**
     * 创建指定数量的模拟工具调用。
     */
    private static List<ToolCall> createToolCalls(int count) {

        List<ToolCall> toolCalls = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            toolCalls.add(new ToolCall(
                    "call-" + i,
                    "queryCredit",
                    "{\"customerId\":\"user-001\"}"
            ));
        }

        return toolCalls;
    }


    /**
     * 测试工具执行成功后，Agent 是否正确生成审计记录。
     */
    @Test
    public void testToolExecutionSuccessCreatesAuditRecord() {

        // 1. 准备模型响应数据：
        // 第一次调用模型时，返回一个工具调用请求。
        // 第二次调用模型时，返回工具执行后的最终回答。
        List<ModelResponse> responses = Arrays.asList(
                new ModelResponse(
                        "准备查询授信额度",
                        Collections.singletonList(
                                new ToolCall(
                                        "call-001",
                                        "queryCredit",
                                        "{\"customerId\":\"C001\"}"
                                )
                        )
                ),
                new ModelResponse(
                        "客户授信额度为 10000 元",
                        null
                )
        );

        // 2. 使用计数器记录模型实际调用次数。
        AtomicInteger modelCallCount = new AtomicInteger(0);

        // 3. 创建模拟模型客户端。
        // 每调用一次 chat()，就返回预先准备好的下一条模型响应。
        ModelClient modelClient = new ModelClient() {

            @Override
            public ModelResponse chat(ModelRequest request) {

                // 获取当前调用次数对应的模型响应，并递增计数器。
                return responses.get(modelCallCount.getAndIncrement());
            }

            @Override
            public String getModelName() {
                return "test-model";
            }
        };

        // 4. 创建模拟工具执行器。
        // 不执行真实的授信查询，直接返回模拟结果。
        ToolExecutor toolExecutor = new ToolExecutor(new CreditTool()) {

            @Override
            public String execute(ToolCall toolCall, UserContext userContext) {

                // 模拟工具成功执行，返回授信额度。
                return "10000";
            }
        };

        // 5. 创建工具执行审计服务。
        // 测试过程中产生的审计记录会保存在这个对象中。
        ToolAuditService auditService = new ToolAuditService();

        // 6. 创建 Agent，并注入自定义审计服务。
        // 这样测试结束后，可以直接读取审计记录进行断言。
        Agent agent = new Agent(
                modelClient,
                toolExecutor,
                new ChatMemory(),
                new SummaryMemory(),
                auditService
        );

        // 7. 执行 Agent，模拟指定用户查询授信额度。
        String result = agent.run(
                "user-001",
                "conversation-001",
                "查询客户 C001 的授信额度"
        );

        // 8. 验证 Agent 最终返回的回答是否正确。
        assertEquals("客户授信额度为 10000 元", result);

        // 9. 验证模型调用次数。
        // 第一次请求工具，第二次根据工具结果生成最终回答。
        assertEquals(2, modelCallCount.get());

        // 10. 获取 Agent 执行过程中产生的全部审计记录。
        List<ToolAuditRecord> records = auditService.getAll();

        // 本次只执行了一个工具，因此应该只有一条审计记录。
        assertEquals(1, records.size());

        // 获取本次工具执行对应的审计记录。
        ToolAuditRecord record = records.get(0);

        // 11. 验证审计记录中的用户身份。
        assertEquals("user-001", record.getUserId());

        // 验证实际执行的工具名称。
        assertEquals("queryCredit", record.getToolName());

        // 验证模型生成的工具调用 ID。
        assertEquals("call-001", record.getToolCallId());

        // 验证工具执行状态为成功。
        assertEquals("SUCCESS", record.getStatus());

        // 12. 验证工具执行开始时间和结束时间均已记录。
        assertNotNull(record.getStartTime());
        assertNotNull(record.getEndTime());

        // 工具执行成功时，不应该存在错误信息。
        assertNull(record.getErrorMessage());

        // 13. 验证结束时间不能早于开始时间。
        assertFalse(
                record.getEndTime().isBefore(record.getStartTime())
        );
    }


    /**
     * 测试工具执行失败后，Agent 是否仍然正确生成审计记录。
     */
    @Test
    public void testToolExecutionFailureCreatesAuditRecord() {

        // 1. 准备模型响应数据。
        // 第一次调用模型时，要求执行 queryCredit 工具。
        // 第二次调用模型时，返回最终回答。
        List<ModelResponse> responses = Arrays.asList(
                new ModelResponse(
                        "准备查询授信额度",
                        Collections.singletonList(
                                new ToolCall(
                                        "call-002",
                                        "queryCredit",
                                        "{\"customerId\":\"C001\"}"
                                )
                        )
                ),
                new ModelResponse(
                        "查询失败，暂时无法获取授信额度",
                        null
                )
        );

        // 2. 使用计数器记录模型调用次数。
        AtomicInteger modelCallCount = new AtomicInteger(0);

        // 3. 创建模拟模型客户端。
        ModelClient modelClient = new ModelClient() {

            @Override
            public ModelResponse chat(ModelRequest request) {

                // 按调用顺序返回预先准备好的模型响应。
                return responses.get(modelCallCount.getAndIncrement());
            }

            @Override
            public String getModelName() {
                return "test-model";
            }
        };

        // 4. 创建模拟工具执行器。
        // 本次故意抛出异常，模拟工具执行失败。
        ToolExecutor toolExecutor = new ToolExecutor(new CreditTool()) {

            @Override
            public String execute(ToolCall toolCall, UserContext userContext) {

                // 模拟工具内部发生异常。
                throw new IllegalStateException("模拟工具执行异常");
            }
        };

        // 5. 创建工具执行审计服务。
        ToolAuditService auditService = new ToolAuditService();

        // 6. 创建 Agent，并注入审计服务。
        Agent agent = new Agent(
                modelClient,
                toolExecutor,
                new ChatMemory(),
                new SummaryMemory(),
                auditService
        );

        // 7. 执行 Agent。
        // 虽然工具执行失败，但 Agent 会将固定错误提示交还模型，
        // 由模型继续生成最终回答。
        String result = agent.run(
                "user-001",
                "conversation-001",
                "查询客户 C001 的授信额度"
        );

        // 8. 验证 Agent 最终回答。
        assertEquals("查询失败，暂时无法获取授信额度", result);

        // 9. 验证模型仍然调用了两次。
        // 第一次请求工具，第二次生成最终回答。
        assertEquals(2, modelCallCount.get());

        // 10. 获取审计记录。
        List<ToolAuditRecord> records = auditService.getAll();

        // 工具虽然执行失败，但仍然应该产生一条审计记录。
        assertEquals(1, records.size());

        ToolAuditRecord record = records.get(0);

        // 11. 验证审计记录中的用户身份。
        assertEquals("user-001", record.getUserId());

        // 验证工具名称。
        assertEquals("queryCredit", record.getToolName());

        // 验证工具调用 ID。
        assertEquals("call-002", record.getToolCallId());

        // 验证执行状态为失败。
        assertEquals("FAILED", record.getStatus());

        // 12. 验证开始时间和结束时间均已记录。
        assertNotNull(record.getStartTime());
        assertNotNull(record.getEndTime());

        // 验证结束时间不早于开始时间。
        assertFalse(
                record.getEndTime().isBefore(record.getStartTime())
        );

        // 13. 验证审计记录保存了异常类型。
        // 不应该直接把内部异常详细信息暴露给模型或审计记录。
        assertEquals("IllegalStateException", record.getErrorMessage());
    }

}
