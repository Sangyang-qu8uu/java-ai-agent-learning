package org.example.agent.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 统一工具定义
 * @since 2026/12/7
 */
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class ToolDefinition {
    private String name;
    private String description;
    private Map<String, Object> parameters;
}
