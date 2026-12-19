
package org.example.agent.tool;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.example.agent.model.ToolCall;
import org.example.agent.model.ToolDefinition;
import org.example.agent.model.UserContext;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 工具注册和执行器
 * @since 2026/12/7
 */
@Slf4j
@Component
public class ToolExecutor {

    @Resource
    public CreditTool creditTool;

    @Resource
    private ExecutorService toolExecutorService;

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
     * 根据模型返回的工具调用执行 Java 方法，并传递当前用户上下文。
     *
     * @param toolCall    模型生成的工具调用
     * @param userContext 当前登录用户上下文
     * @return 工具执行结果
     */
    public String execute(ToolCall toolCall, UserContext userContext) {
        String argumentsJson = toolCall.getArgumentsJson();
        final ObjectMapper objectMapper = new ObjectMapper();
        JsonNode arguments = null;
        try {
            arguments = objectMapper.readTree(argumentsJson);
        } catch (JsonProcessingException e) {
            log.info("工具解析失败：", e);
        }
        JsonNode customerIdNode = arguments.get("customerId");
        // 10. 获取客户编号并去除首尾空格
        String customerId = customerIdNode.asText().trim();
        // 13. 参数校验通过，提交工具任务到线程池
        Future<String> future = toolExecutorService.submit(
                () -> creditTool.queryCredit(customerId, userContext)
        );

        try {
            // 最多等待 3 秒获取工具执行结果
            String result = future.get(3000, TimeUnit.MILLISECONDS);
            log.info("工具执行成功，toolName={}", toolCall.getName());
            return result;
        } catch (Exception e) {
            throw new IllegalStateException("工具执行发生异常", e);
        }
    }
}
