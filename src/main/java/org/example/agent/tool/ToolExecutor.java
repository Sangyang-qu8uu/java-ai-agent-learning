package org.example.agent.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.agent.model.ToolCall;
import org.example.agent.model.ToolDefinition;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 工具注册和执行器
 * @since 2026/12/7
 */
public class ToolExecutor {

    private final CreditTool creditTool;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ToolExecutor(CreditTool creditTool) {
        this.creditTool = creditTool;
    }

    /**
     * 获取当前注册的工具定义。
     *
     * @return 工具定义列表
     */
    public List<ToolDefinition> getToolDefinitions() {

        Map<String, Object> customerIdProperty = Map.of(
                "type", "string",
                "description", "需要查询授信额度的客户编号"
        );

        Map<String, Object> parameters = Map.of(
                "type", "object",
                "properties", Map.of(
                        "customerId", customerIdProperty
                ),
                "required", List.of("customerId"),
                "additionalProperties", false
        );

        return Collections.singletonList(
                new ToolDefinition(
                        "queryCredit",
                        "根据客户编号查询客户的授信额度",
                        parameters
                )
        );
    }

    /**
     * 根据模型返回的工具调用执行 Java 方法。
     *
     * @param toolCall 模型生成的工具调用
     * @return 工具执行结果
     */
    public String execute(ToolCall toolCall) {

        if (!"queryCredit".equals(toolCall.getName())) {
            throw new IllegalArgumentException(
                    "不支持的工具：" + toolCall.getName()
            );
        }

        try {
            // 解析模型返回的 JSON 参数
            JsonNode arguments = objectMapper.readTree(
                    toolCall.getArgumentsJson()
            );

            String customerId = arguments
                    .path("customerId")
                    .asText("");

            if (customerId.isBlank()) {
                throw new IllegalArgumentException("客户编号不能为空");
            }

            // 真正执行 Java 业务方法
            return creditTool.queryCredit(customerId);

        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "工具执行失败：" + e.getMessage(), e
            );
        }
    }
}
