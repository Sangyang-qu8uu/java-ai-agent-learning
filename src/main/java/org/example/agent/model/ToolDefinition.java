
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
 * @description 统一工具定义，用于描述 Agent 可调用的工具及其参数结构
 * @since 2026/12/7
 */
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class ToolDefinition {

    /**
     * 工具名称。
     *
     * 该名称需要与 ToolService 实现类中定义的工具名称保持一致，
     * LLM 返回 ToolCall 时，会通过该名称匹配具体的工具实现。
     *
     * 例如：queryCredit、knowledgeSearch。
     */
    private String name;

    /**
     * 工具功能描述。
     *
     * 用于向 LLM 说明当前工具的用途，
     * 帮助模型判断什么场景下应该调用该工具。
     */
    private String description;

    /**
     * 工具参数定义。
     *
     * 使用 Map 描述 JSON Schema 结构，
     * 告诉 LLM 调用当前工具时需要提供哪些参数、
     * 每个参数的数据类型以及参数是否必填。
     *
     * 例如：
     * {
     *     "type": "object",
     *     "properties": {
     *         "customerId": {
     *             "type": "string",
     *             "description": "客户编号"
     *         }
     *     },
     *     "required": ["customerId"]
     * }
     */
    private Map<String, Object> parameters;
}
