package org.example.agent.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 统一模型响应对象
 * @since 2026/12/7
 */
public class ModelResponse {

    private String content;
    private List<ToolCall> toolCalls = new ArrayList<>();

    public ModelResponse() {
    }

    public ModelResponse(String content, List<ToolCall> toolCalls) {
        this.content = content;
        this.toolCalls = toolCalls == null ? new ArrayList<>() : toolCalls;
    }

    public String getContent() {
        return content;
    }

    public List<ToolCall> getToolCalls() {
        return toolCalls;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public void setToolCalls(List<ToolCall> toolCalls) {
        this.toolCalls = toolCalls;
    }

    /**
     * 判断模型是否要求调用工具。
     *
     * @return 存在工具调用时返回 true
     */
    public boolean hasToolCalls() {
        return toolCalls != null && !toolCalls.isEmpty();
    }
}
