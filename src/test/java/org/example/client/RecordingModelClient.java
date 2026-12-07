package org.example.client;

import org.example.agent.model.ModelClient;
import org.example.agent.model.ModelRequest;
import org.example.agent.model.ModelResponse;

import java.util.ArrayList;
import java.util.List;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 用于测试的模拟模型客户端，记录模型请求消息
 * @since 2026/12/7
 */
public class RecordingModelClient implements ModelClient {

    /**
     * 记录每次模型请求携带的消息数量。
     */
    private final List<Integer> messageCounts = new ArrayList<>();

    /**
     * 记录每次模型请求的 System Prompt
     */
    private final List<String> systemPrompts = new ArrayList<>();

    /**
     * 模拟模型调用，记录消息数量并返回固定回答。
     *
     * @param request 模型请求
     * @return 模拟模型响应
     */
    @Override
    public ModelResponse chat(ModelRequest request) {

        // 记录本次请求的消息数量
        messageCounts.add(request.getMessages().size());

        // 记录本次请求的 System Prompt
        systemPrompts.add(request.getSystemPrompt());

        // 模拟模型返回普通回答
        return new ModelResponse("收到", null);
    }

    @Override
    public String getModelName() {
        return "recording-model";
    }

    public List<Integer> getMessageCounts() {
        return new ArrayList<>(messageCounts);
    }

    /**
     * 获取每次模型请求的 System Prompt。
     *
     * @return System Prompt 列表
     */
    public List<String> getSystemPrompts() {
        return new ArrayList<>(systemPrompts);
    }
}
