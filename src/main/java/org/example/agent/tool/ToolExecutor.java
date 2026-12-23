
package org.example.agent.tool;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.example.agent.api.ToolService;
import org.example.agent.model.ToolCall;
import org.example.agent.model.ToolDefinition;
import org.example.agent.model.UserContext;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.*;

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
    private ExecutorService toolExecutorService;

    /**
     * 工具注册表。
     *
     * Key：工具名称。
     * Value：工具具体实现。
     *
     * 例如：
     * queryCredit -> CreditTool
     * knowledgeSearch -> KnowledgeSearchTool
     */
    private final Map<String, ToolService> toolServiceMap = new HashMap<>();

    /**
     * JSON 序列化和反序列化工具。
     */
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 构造方法。
     *
     * Spring 会自动注入所有实现 ToolService 接口的 Bean，
     * 从而实现工具的自动发现和注册。
     *
     * @param toolServices 所有工具实现
     */
    public ToolExecutor(List<ToolService> toolServices) {

        // 遍历 Spring 注入的所有工具
        for (ToolService toolService : toolServices) {

            // 获取当前工具定义
            ToolDefinition definition = toolService.getDefinition();

            if (definition == null || definition.getName() == null
                    || definition.getName().isBlank()) {
                throw new IllegalStateException("工具定义不能为空，且工具名称不能为空");
            }

            // 获取工具名称
            String toolName = definition.getName();

            // 检查工具名称是否重复
            if (toolServiceMap.containsKey(toolName)) {
                throw new IllegalStateException("存在重复的工具名称：" + toolName);
            }

            // 将工具名称和具体实现建立映射关系
            toolServiceMap.put(toolName, toolService);

            log.info("工具注册成功，toolName={}", toolName);
        }
    }


    /**
     * 获取当前注册的所有工具定义。
     *
     * 将所有工具的定义统一收集起来，提供给 LLM Function Calling 使用。
     *
     * @return 工具定义列表
     */
    public List<ToolDefinition> getToolDefinitions() {

        List<ToolDefinition> definitions = new ArrayList<>();

        // 遍历所有已注册工具
        for (ToolService toolService : toolServiceMap.values()) {

            // 获取每个工具自己的定义
            definitions.add(toolService.getDefinition());
        }

        return definitions;
    }

    /**
     * 根据模型返回的工具调用执行对应的工具。
     *
     * @param toolCall    模型生成的工具调用
     * @param userContext 当前登录用户上下文
     * @return 工具执行结果
     */
    public String execute(ToolCall toolCall, UserContext userContext) {

        // 校验工具调用对象
        if (toolCall == null) {
            throw new IllegalArgumentException("工具调用对象不能为空");
        }

        // 获取模型指定的工具名称
        String toolName = toolCall.getName();

        if (toolName == null || toolName.isBlank()) {
            throw new IllegalArgumentException("工具名称不能为空");
        }

        // 根据工具名称查找具体的工具实现
        ToolService toolService = toolServiceMap.get(toolName);

        if (toolService == null) {
            throw new IllegalArgumentException("未注册的工具：" + toolName);
        }

        // 获取模型生成的参数 JSON
        String argumentsJson = toolCall.getArgumentsJson();

        final JsonNode arguments;

        try {
            // 将 JSON 字符串解析为 JsonNode
            arguments = objectMapper.readTree(argumentsJson);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("工具参数 JSON 解析失败", e);
        }

        // 校验工具参数必须是 JSON 对象
        if (arguments == null || !arguments.isObject()) {
            throw new IllegalArgumentException("工具参数必须是 JSON 对象");
        }

        // 提交工具执行任务到线程池
        Future<String> future = toolExecutorService.submit(
                () -> toolService.execute(arguments, userContext)
        );

        try {
            // 最多等待 3 秒获取工具执行结果
            String result = future.get(3000, TimeUnit.MILLISECONDS);

            log.info("工具执行成功，toolName={}", toolName);

            return result;

        } catch (TimeoutException e) {

            // 工具执行超时，尝试取消任务
            future.cancel(true);

            throw new IllegalStateException("工具执行超时，toolName=" + toolName, e);

        } catch (InterruptedException e) {

            // 恢复线程中断状态
            Thread.currentThread().interrupt();

            future.cancel(true);

            throw new IllegalStateException("工具执行被中断，toolName=" + toolName, e);

        } catch (ExecutionException e) {

            // 获取工具内部实际抛出的异常
            throw new IllegalStateException(
                    "工具执行发生异常，toolName=" + toolName,
                    e.getCause()
            );
        }
    }
}
