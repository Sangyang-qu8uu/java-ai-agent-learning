package org.example.agent.model;

import java.util.Map;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 统一工具定义
 * @since 2026/12/7
 */
public class ToolDefinition {

    private String name;
    private String description;
    private Map<String, Object> parameters;

    public ToolDefinition() {
    }

    public ToolDefinition(String name, String description,
                          Map<String, Object> parameters) {
        this.name = name;
        this.description = description;
        this.parameters = parameters;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public Map<String, Object> getParameters() {
        return parameters;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setParameters(Map<String, Object> parameters) {
        this.parameters = parameters;
    }
}
