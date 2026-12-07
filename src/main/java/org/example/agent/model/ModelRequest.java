package org.example.agent.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 统一模型请求对象
 * @since 2026/12/7
 */
public class ModelRequest {

    private String systemPrompt;
    private String userMessage;
    private List<ModelMessage> messages = new ArrayList<>();
    private List<ToolDefinition> tools = new ArrayList<>();

    public ModelRequest() {
    }

    /**
     * 兼容原来的单轮对话请求。
     */
    public ModelRequest(String systemPrompt, String userMessage,
                        List<ToolDefinition> tools) {
        this.systemPrompt = systemPrompt;
        this.userMessage = userMessage;
        this.messages.add(ModelMessage.user(userMessage));
        this.tools = tools == null ? new ArrayList<>() : tools;
    }

    /**
     * 创建支持多轮消息历史的请求。
     */
    public ModelRequest(String systemPrompt,
                        List<ModelMessage> messages,
                        List<ToolDefinition> tools) {
        this.systemPrompt = systemPrompt;
        this.messages = messages == null
                ? new ArrayList<>()
                : new ArrayList<>(messages);
        this.tools = tools == null ? new ArrayList<>() : tools;

        // 保留最后一条用户消息，兼容尚未改造的客户端
        for (int i = this.messages.size() - 1; i >= 0; i--) {
            ModelMessage message = this.messages.get(i);
            if ("user".equals(message.getRole())) {
                this.userMessage = message.getContent();
                break;
            }
        }
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public String getUserMessage() {
        return userMessage;
    }

    public List<ModelMessage> getMessages() {
        return messages;
    }

    public List<ToolDefinition> getTools() {
        return tools;
    }
}
