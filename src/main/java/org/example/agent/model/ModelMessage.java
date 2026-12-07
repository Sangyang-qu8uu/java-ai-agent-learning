package org.example.agent.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 统一对话消息对象
 * @since 2026/12/7
 */
public class ModelMessage {

    private String role;
    private String content;
    private String toolCallId;
    private List<ToolCall> toolCalls = new ArrayList<>();

    public ModelMessage() {
    }

    public ModelMessage(String role, String content) {
        this.role = role;
        this.content = content;
    }

    public ModelMessage(String role, String content,
                        String toolCallId, List<ToolCall> toolCalls) {
        this.role = role;
        this.content = content;
        this.toolCallId = toolCallId;
        this.toolCalls = toolCalls == null
                ? new ArrayList<>()
                : toolCalls;
    }

    public static ModelMessage user(String content) {
        return new ModelMessage("user", content);
    }

    public static ModelMessage assistant(String content,
                                          List<ToolCall> toolCalls) {
        return new ModelMessage("assistant", content, null, toolCalls);
    }

    public static ModelMessage tool(String toolCallId, String content) {
        return new ModelMessage("tool", content, toolCallId, null);
    }

    public String getRole() {
        return role;
    }

    public String getContent() {
        return content;
    }

    public String getToolCallId() {
        return toolCallId;
    }

    public List<ToolCall> getToolCalls() {
        return toolCalls;
    }
}
