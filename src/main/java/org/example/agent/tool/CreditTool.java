
package org.example.agent.tool;

import com.fasterxml.jackson.databind.JsonNode;
import org.example.agent.api.ToolService;
import org.example.agent.model.ToolDefinition;
import org.example.agent.model.UserContext;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 客户授信额度查询工具
 * @since 2026/12/7
 */
@Service
public class CreditTool implements ToolService {

    /**
     * 获取授信额度查询工具的定义。
     *
     * 该定义会提供给 LLM Function Calling，
     * 让模型知道工具的名称、用途以及需要传递的参数。
     *
     * @return 授信额度查询工具定义
     */
    @Override
    public ToolDefinition getDefinition() {

        // 定义客户编号参数的 JSON Schema
        Map<String, Object> customerIdProperty = Map.of(
                "type", "string",
                "description", "需要查询授信额度的客户编号"
        );

        // 定义工具的整体参数结构
        Map<String, Object> parameters = Map.of(
                "type", "object",
                "properties", Map.of(
                        "customerId", customerIdProperty
                ),
                "required", List.of("customerId"),
                "additionalProperties", false
        );

        // 返回完整的工具定义
        return new ToolDefinition(
                "queryCredit",
                "根据客户编号查询客户的授信额度",
                parameters
        );
    }

    /**
     * 执行授信额度查询工具。
     *
     * @param arguments   LLM 生成的工具参数
     * @param userContext 当前登录用户上下文
     * @return 授信查询结果
     */
    @Override
    public String execute(JsonNode arguments, UserContext userContext) {

        // 校验参数对象是否为空
        if (arguments == null || !arguments.isObject()) {
            throw new IllegalArgumentException("工具参数必须是 JSON 对象");
        }

        // 获取客户编号参数
        JsonNode customerIdNode = arguments.get("customerId");

        // 校验客户编号是否存在以及类型是否正确
        if (customerIdNode == null
                || !customerIdNode.isTextual()
                || customerIdNode.asText().isBlank()) {
            throw new IllegalArgumentException("客户编号不能为空");
        }

        // 获取客户编号并去除首尾空格
        String customerId = customerIdNode.asText().trim();

        // 调用具体的授信查询业务
        return queryCredit(customerId, userContext);
    }

    /**
     * 查询客户授信额度，并进行用户权限校验。
     *
     * @param customerId  需要查询的客户编号
     * @param userContext 当前登录用户上下文
     * @return 授信查询结果
     */
    public String queryCredit(String customerId, UserContext userContext) {

        // 校验用户上下文，避免空指针异常
        if (userContext == null) {
            throw new IllegalArgumentException("用户上下文不能为空");
        }

        // 从可信上下文获取当前登录用户，而不是使用模型传入的身份
        String currentUserId = userContext.getCurrentUserId();

        // 校验当前登录用户是否存在
        if (currentUserId == null || currentUserId.isBlank()) {
            throw new SecurityException("当前登录用户身份无效");
        }

        // 当前模拟规则：用户只能查询自己的授信额度
        if (!currentUserId.equals(customerId)) {
            throw new SecurityException("无权查询该客户的授信额度");
        }

        // TODO 实际项目中可以在这里查询 MySQL
        return "客户" + customerId + "的授信额度为50万元";
    }
}
