package org.example.agent.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 统一工具调用信息
 * @since 2026/12/7
 */
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class ToolCall {
    private String id;
    private String name;
    private String argumentsJson;
}
