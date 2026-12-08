
package org.example.client;

import org.example.agent.exception.ModelCallException;
import org.example.agent.model.ModelClient;
import org.example.agent.model.ModelRequest;
import org.example.agent.model.ModelResponse;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 用于测试的模拟模型客户端，记录模型请求并支持并发测试
 * @since 2026/12/7
 */
public class RecordingModelClient implements ModelClient {

    /**
     * 控制模型调用失败次数，支持失败指定次数后恢复成功。
     */
    private final AtomicInteger failuresRemaining = new AtomicInteger(0);

    /**
     * 记录每次模型请求携带的消息数量。
     */
    private final List<Integer> messageCounts = new CopyOnWriteArrayList<>();

    /**
     * 记录每次模型请求的 System Prompt。
     */
    private final List<String> systemPrompts = new CopyOnWriteArrayList<>();

    /**
     * 记录模型调用次数，支持多线程安全计数。
     */
    private final AtomicInteger chatCount = new AtomicInteger(0);

    /**
     * 控制是否模拟模型调用失败。
     */
    private volatile boolean failOnChat;

    /**
     * 模型调用前执行的测试钩子，用于控制并发测试时机。
     */
    private volatile Runnable onChat;

    /**
     * 模拟模型调用，记录请求信息并返回固定回答。
     *
     * @param request 模型请求
     * @return 模拟模型响应
     */
    @Override
    public ModelResponse chat(ModelRequest request) {

        // 记录本次模型请求
        chatCount.incrementAndGet();
        messageCounts.add(request.getMessages().size());
        systemPrompts.add(request.getSystemPrompt());

        // 执行测试钩子，允许测试线程阻塞或同步
        if (onChat != null) {
            onChat.run();
        }

        // 模拟指定次数的可重试模型调用失败
        if (failuresRemaining.getAndUpdate(
                value -> Math.max(0, value - 1)) > 0) {

            throw new ModelCallException(
                    "模拟模型调用失败",
                    true,
                    new RuntimeException("模拟网络超时")
            );
        }

        // 模拟模型调用失败
        if (failOnChat) {
            throw new RuntimeException("模拟模型调用失败");
        }

        // 返回固定的模拟响应
        return new ModelResponse("收到", null);
    }
    /**
     * 设置模型需要连续失败的次数。
     *
     * @param count 失败次数
     */
    public void setFailuresBeforeSuccess(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("失败次数不能小于 0");
        }

        failuresRemaining.set(count);
    }
    /**
     * 获取模型名称。
     *
     * @return 模拟模型名称
     */
    @Override
    public String getModelName() {
        return "recording-model";
    }

    /**
     * 获取每次模型请求携带的消息数量。
     *
     * @return 消息数量列表副本
     */
    public List<Integer> getMessageCounts() {
        return List.copyOf(messageCounts);
    }

    /**
     * 获取每次模型请求的 System Prompt。
     *
     * @return System Prompt 列表副本
     */
    public List<String> getSystemPrompts() {
        return List.copyOf(systemPrompts);
    }

    /**
     * 获取模型调用次数。
     *
     * @return 模型调用次数
     */
    public int getChatCount() {
        return chatCount.get();
    }

    /**
     * 设置是否模拟模型调用失败。
     *
     * @param failOnChat 是否模拟失败
     */
    public void setFailOnChat(boolean failOnChat) {
        this.failOnChat = failOnChat;
    }

    /**
     * 设置模型调用前执行的测试钩子。
     *
     * @param onChat 测试钩子
     */
    public void setOnChat(Runnable onChat) {
        this.onChat = onChat;
    }
}
