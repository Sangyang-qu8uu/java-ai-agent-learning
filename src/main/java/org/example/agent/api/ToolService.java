
package org.example.agent.api;

import com.fasterxml.jackson.databind.JsonNode;
import org.example.agent.model.ToolDefinition;
import org.example.agent.model.UserContext;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description Agent 工具统一接口
 * @since 2026/12/18
 */
public interface ToolService {

    /**
     * 获取工具定义，提供给 LLM Function Calling 使用
     *
     * @return 工具定义
     */
    ToolDefinition getDefinition();

    /**
     * 执行工具
     *
     * @param arguments 工具参数
     * @param userContext 当前用户上下文
     * @return 工具执行结果
     */
    String execute(JsonNode arguments, UserContext userContext);
}
