package org.example.agent;

import org.example.agent.core.Agent;
import org.example.agent.exception.ModelCallException;
import org.example.client.RecordingModelClient;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 模型调用重试、重试耗尽
 * @since 2026/12/11
 */
public class AgentRetryTest {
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
