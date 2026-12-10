
package org.example.agent.tool;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.agent.exception.ToolExecutionTimeoutException;
import org.example.agent.model.ToolCall;
import org.example.agent.model.ToolDefinition;
import org.example.agent.model.UserContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 工具注册和执行器
 * @since 2026/12/7
 */
public class ToolExecutor implements AutoCloseable{

    private static final Logger log = LoggerFactory.getLogger(ToolExecutor.class);

    /** 工具参数 JSON 最大字符数，防止传入超大参数 */
    private static final int MAX_ARGUMENTS_LENGTH = 10 * 1024;

    /** 客户编号最大长度 */
    private static final int MAX_CUSTOMER_ID_LENGTH = 32;

    /**
     * 默认工具执行超时时间，单位：毫秒。
     */
    private static final long DEFAULT_TOOL_TIMEOUT_MILLIS = 3000;

    /**
     * 当前工具执行超时时间。
     */
    private final long toolTimeoutMillis;

    /**
     * 工具执行线程池，最多允许 4 个工具任务并发执行。
     */
    private final ExecutorService toolExecutorService =
            Executors.newFixedThreadPool(4);

    /** 当前学习项目使用的客户编号格式 */
    private static final Pattern CUSTOMER_ID_PATTERN =
            Pattern.compile("^[a-zA-Z0-9_-]{1,32}$");

    private final CreditTool creditTool;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 创建工具执行器，使用默认超时时间。
     *
     * @param creditTool 授信查询工具
     */
    public ToolExecutor(CreditTool creditTool) {
        this(creditTool, DEFAULT_TOOL_TIMEOUT_MILLIS);
    }

    /**
     * 创建工具执行器，允许自定义超时时间。
     *
     * @param creditTool 授信查询工具
     * @param toolTimeoutMillis 工具执行超时时间，单位：毫秒
     */
    public ToolExecutor(CreditTool creditTool, long toolTimeoutMillis) {

        this.creditTool = Objects.requireNonNull(
                creditTool, "creditTool 不能为空"
        );

        if (toolTimeoutMillis <= 0) {
            throw new IllegalArgumentException("工具执行超时时间必须大于 0");
        }

        this.toolTimeoutMillis = toolTimeoutMillis;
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
     * 根据模型返回的工具调用执行 Java 方法，并传递当前用户上下文。
     *
     * @param toolCall 模型生成的工具调用
     * @param userContext 当前登录用户上下文
     * @return 工具执行结果
     */
    public String execute(ToolCall toolCall, UserContext userContext) {

        // 1. 校验工具调用对象
        if (toolCall == null) {
            log.warn("工具执行失败：工具调用对象为空");
            throw new IllegalArgumentException("工具调用不能为空");
        }

        // 2. 校验工具名称
        if (!"queryCredit".equals(toolCall.getName())) {
            log.warn("工具执行失败：不支持的工具，toolName={}",
                    toolCall.getName());
            throw new IllegalArgumentException("不支持的工具");
        }

        // 3. 校验 JSON 参数是否为空
        String argumentsJson = toolCall.getArgumentsJson();

        if (argumentsJson == null || argumentsJson.isBlank()) {
            log.warn("工具执行失败：工具参数为空，toolName={}",
                    toolCall.getName());
            throw new IllegalArgumentException("工具参数不能为空");
        }

        // 4. 限制 JSON 参数长度，避免处理超大参数
        if (argumentsJson.length() > MAX_ARGUMENTS_LENGTH) {
            log.warn("工具参数校验失败：JSON 参数超过长度限制");
            throw new IllegalArgumentException("工具参数过长");
        }

        // 5. 解析 JSON 参数
        final JsonNode arguments;

        try {
            arguments = objectMapper.readTree(argumentsJson);
        } catch (JsonProcessingException e) {
            log.warn("工具参数 JSON 格式不正确，toolName={}",
                    toolCall.getName());
            throw new IllegalArgumentException("工具参数格式不正确", e);
        }

        // 6. 校验 JSON 根节点必须是对象
        if (arguments == null || !arguments.isObject()) {
            log.warn("工具参数校验失败：JSON 根节点必须是对象");
            throw new IllegalArgumentException("工具参数必须是 JSON 对象");
        }

        // 7. 校验是否存在未定义的参数
        Iterator<String> fieldNames = arguments.fieldNames();

        while (fieldNames.hasNext()) {
            String fieldName = fieldNames.next();

            if (!"customerId".equals(fieldName)) {
                log.warn("工具参数校验失败：存在未知参数，fieldName={}",
                        fieldName);
                throw new IllegalArgumentException(
                        "不支持的工具参数：" + fieldName
                );
            }
        }

        // 8. 校验必填参数是否存在
        if (!arguments.has("customerId")) {
            log.warn("工具参数校验失败：缺少必填参数 customerId");
            throw new IllegalArgumentException("缺少必填参数：customerId");
        }

        JsonNode customerIdNode = arguments.get("customerId");

        // 9. 校验参数类型必须是字符串
        if (!customerIdNode.isTextual()) {
            log.warn("工具参数校验失败：customerId 必须是字符串");
            throw new IllegalArgumentException("customerId 必须是字符串");
        }

        // 10. 获取客户编号并去除首尾空格
        String customerId = customerIdNode.asText().trim();

        if (customerId.isEmpty()) {
            log.warn("工具参数校验失败：customerId 不能为空");
            throw new IllegalArgumentException("customerId 不能为空");
        }

        // 11. 校验客户编号长度
        if (customerId.length() > MAX_CUSTOMER_ID_LENGTH) {
            log.warn("工具参数校验失败：customerId 超过长度限制");
            throw new IllegalArgumentException("customerId 长度不能超过32位");
        }

        // 12. 校验客户编号格式
        if (!CUSTOMER_ID_PATTERN.matcher(customerId).matches()) {
            log.warn("工具参数校验失败：customerId 格式不正确");
            throw new IllegalArgumentException("customerId 格式不正确");
        }

        // 13. 参数校验通过，提交工具任务到线程池
        Future<String> future = toolExecutorService.submit(
                () -> creditTool.queryCredit(customerId, userContext)
        );

        try {
            // 最多等待 3 秒获取工具执行结果
            String result = future.get(toolTimeoutMillis, TimeUnit.MILLISECONDS);

            log.info("工具执行成功，toolName={}", toolCall.getName());

            return result;

        } catch (TimeoutException e) {

            // 超时后尝试中断正在执行的任务
            future.cancel(true);

            log.warn("工具执行超时，toolName={}", toolCall.getName());

            throw new ToolExecutionTimeoutException(
                    "工具执行超时：" + toolCall.getName(), e
            );

        } catch (InterruptedException e) {

            // 恢复当前线程的中断状态
            Thread.currentThread().interrupt();

            future.cancel(true);

            throw new IllegalStateException("等待工具执行结果时线程被中断", e);

        } catch (ExecutionException e) {

            // 获取工具任务真正抛出的异常
            Throwable cause = e.getCause();

            // 保留原有运行时异常类型，例如 SecurityException
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }

            // 保留 Error 类型
            if (cause instanceof Error) {
                throw (Error) cause;
            }

            throw new IllegalStateException("工具执行发生异常", cause);
        }
    }
    /**
     * 关闭工具执行线程池，释放线程资源。
     */
    @Override
    public void close() {
        toolExecutorService.shutdownNow();
    }
}
