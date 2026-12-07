
package org.example.agent.core;

import org.example.agent.memory.ChatMemory;
import org.example.agent.memory.SummaryMemory;
import org.example.agent.model.*;
import org.example.agent.tool.ToolExecutor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description Agent 核心协调类，负责协调模型和工具执行
 * @since 2026/12/7
 */
public class Agent {

    private static final int MAX_TOOL_ROUNDS = 5;

    private final ModelClient modelClient;
    private final ToolExecutor toolExecutor;
    private final ChatMemory chatMemory;
    private final SummaryMemory summaryMemory;

    /**
     * 普通对话模式。
     *
     * @param modelClient 大模型客户端
     */
    public Agent(ModelClient modelClient) {
        this(modelClient, null, new ChatMemory(), new SummaryMemory());
    }

    /**
     * Function Calling 模式。
     *
     * @param modelClient 大模型客户端
     * @param toolExecutor 工具执行器
     */
    public Agent(ModelClient modelClient, ToolExecutor toolExecutor) {
        this(modelClient, toolExecutor, new ChatMemory(), new SummaryMemory());
    }

    /**
     * 完整模式，支持工具调用和聊天记忆。
     * 为兼容原有代码，保留此构造方法。
     *
     * @param modelClient 大模型客户端
     * @param toolExecutor 工具执行器
     * @param chatMemory 聊天记忆管理器
     */
    public Agent(ModelClient modelClient,
                 ToolExecutor toolExecutor,
                 ChatMemory chatMemory) {
        this(modelClient, toolExecutor, chatMemory, new SummaryMemory());
    }

    /**
     * 完整模式，支持工具调用、聊天记忆和摘要记忆。
     *
     * @param modelClient 大模型客户端
     * @param toolExecutor 工具执行器
     * @param chatMemory 聊天记忆管理器
     * @param summaryMemory 摘要记忆管理器
     */
    public Agent(ModelClient modelClient,
                 ToolExecutor toolExecutor,
                 ChatMemory chatMemory,
                 SummaryMemory summaryMemory) {
        this.modelClient = Objects.requireNonNull(modelClient, "modelClient 不能为空");
        this.toolExecutor = toolExecutor;
        this.chatMemory = Objects.requireNonNull(chatMemory, "chatMemory 不能为空");
        this.summaryMemory = Objects.requireNonNull(summaryMemory, "summaryMemory 不能为空");
    }

    /**
     * 执行单次用户任务，不保存聊天记忆。
     *
     * @param message 用户输入
     * @return 最终模型回答
     */
    public String run(String message) {
        return execute(new ArrayList<>(), message, null);
    }

    /**
     * 执行多轮对话，自动读取和保存聊天记忆及摘要。
     *
     * @param userId 用户 ID
     * @param conversationId 会话 ID
     * @param message 用户输入
     * @return 最终模型回答
     */
    public String run(String userId, String conversationId, String message) {

        // 1. 获取完整历史记录
        List<ModelMessage> history =
                chatMemory.getMessages(userId, conversationId);

        // 2. 获取最近 10 轮，作为本次模型上下文
        List<ModelMessage> recentMessages =
                chatMemory.getRecentMessages(userId, conversationId, 10);

        // 3. 获取当前会话的历史摘要
        String summary = summaryMemory.getSummary(userId, conversationId);

        // 4. 复制最近消息，避免修改原始历史记录
        List<ModelMessage> messages = new ArrayList<>(recentMessages);

        // 5. 记录本次执行前的消息数量
        int originalSize = messages.size();

        // 6. 执行本轮对话，同时传入历史摘要
        String result = execute(messages, message, summary);

        // 7. 提取本轮新增消息
        List<ModelMessage> newMessages = new ArrayList<>(
                messages.subList(originalSize, messages.size())
        );

        // 8. 将本轮新增消息追加到完整历史
        history.addAll(newMessages);

        // 9. 保存完整历史记录
        chatMemory.saveMessages(userId, conversationId, history);

        return result;
    }

    /**
     * Agent 核心执行逻辑，统一处理普通对话和工具调用。
     *
     * @param messages 当前对话历史
     * @param message 用户输入
     * @param summary 历史对话摘要
     * @return 最终模型回答
     */
    private String execute(List<ModelMessage> messages,
                           String message,
                           String summary) {

        System.out.println("========== Agent 开始执行 ==========");
        System.out.println("当前使用模型：" + modelClient.getModelName());

        // 将本次用户输入加入对话历史
        messages.add(ModelMessage.user(message));

        // 获取当前可用工具
        List<ToolDefinition> tools = toolExecutor == null
                ? Collections.emptyList()
                : toolExecutor.getToolDefinitions();

        // 组装 System Prompt，将历史摘要作为背景上下文
        String systemPrompt = "你是一名专业的 Java AI Agent 助手。";

        if (summary != null && !summary.trim().isEmpty()) {
            systemPrompt += "\n以下是该会话的历史对话摘要，请作为背景信息参考：\n"
                    + summary;
        }

        if (toolExecutor != null) {
            systemPrompt += "\n如果需要查询授信额度，请使用 queryCredit 工具。";
        }

        for (int round = 0; round < MAX_TOOL_ROUNDS; round++) {

            // 构建统一模型请求，携带摘要和原始对话消息
            ModelRequest request = new ModelRequest(
                    systemPrompt,
                    messages,
                    tools
            );

            System.out.println("正在请求大模型...");

            // 请求模型
            ModelResponse response = modelClient.chat(request);

            // 模型没有要求调用工具，说明可以返回最终回答
            if (!response.hasToolCalls()) {

                System.out.println("========== 模型最终回复 ==========");
                System.out.println(response.getContent());
                System.out.println("========== Agent 执行结束 ==========");

                // 将模型最终回答加入聊天历史
                messages.add(ModelMessage.assistant(response.getContent(), null));

                return response.getContent();
            }

            if (toolExecutor == null) {
                throw new IllegalStateException("当前 Agent 没有配置工具执行器");
            }

            System.out.println("模型请求调用工具...");

            // 保存 assistant 的工具调用消息
            messages.add(
                    ModelMessage.assistant(
                            response.getContent(),
                            response.getToolCalls()
                    )
            );

            // 逐个执行模型请求的工具
            for (ToolCall toolCall : response.getToolCalls()) {

                System.out.println("工具名称：" + toolCall.getName());
                System.out.println("工具参数：" + toolCall.getArgumentsJson());

                try {
                    String result = toolExecutor.execute(toolCall);

                    System.out.println("工具执行结果：" + result);

                    // 将工具结果交还模型
                    messages.add(
                            ModelMessage.tool(toolCall.getId(), result)
                    );

                } catch (Exception e) {

                    // 将工具执行失败的信息交还模型，让模型处理
                    messages.add(
                            ModelMessage.tool(
                                    toolCall.getId(),
                                    "工具执行失败：" + e.getMessage()
                            )
                    );
                }
            }
        }

        throw new IllegalStateException(
                "Agent 工具调用次数超过限制：" + MAX_TOOL_ROUNDS
        );
    }
}
