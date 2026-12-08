package org.example.agent.model.client;

import com.openai.client.OpenAIClient;
import com.openai.core.JsonValue;
import com.openai.errors.OpenAIIoException;
import com.openai.errors.OpenAIRetryableException;
import com.openai.errors.OpenAIServiceException;
import com.openai.models.ChatModel;
import com.openai.models.FunctionDefinition;
import com.openai.models.FunctionParameters;
import com.openai.models.chat.completions.*;
import org.example.agent.exception.ModelCallException;
import org.example.agent.model.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 这是一个公共实现，专门处理 OpenAI 兼容协议的调用
 * @since 2026/12/7
 */
public class OpenAICompatibleModelClient implements ModelClient {

    private final OpenAIClient client;
    private final String modelName;

    public OpenAICompatibleModelClient(
            OpenAIClient client,
            String modelName) {
        this.client = client;
        this.modelName = modelName;
    }

    /**
     * 请求大模型并获取响应。
     *
     * @param request 统一模型请求
     * @return 统一模型响应
     */
    @Override
    public ModelResponse chat(ModelRequest request) {

        ChatCompletionCreateParams.Builder builder =
                ChatCompletionCreateParams.builder()
                        .model(ChatModel.of(modelName));

        if (request.getSystemPrompt() != null
                && !request.getSystemPrompt().isBlank()) {
            builder.addSystemMessage(request.getSystemPrompt());
        }

        // 将历史消息转换成 OpenAI 兼容协议消息
        for (ModelMessage message : request.getMessages()) {

            switch (message.getRole()) {

                case "user":
                    builder.addUserMessage(message.getContent());
                    break;

                case "assistant":

                    // 模型没有请求工具时，直接追加普通回复
                    if (message.getToolCalls() == null
                            || message.getToolCalls().isEmpty()) {
                        builder.addAssistantMessage(message.getContent());
                        break;
                    }

                    // 模型请求工具时，需要保留完整的工具调用信息
                    ChatCompletionAssistantMessageParam.Builder assistantBuilder =
                            ChatCompletionAssistantMessageParam.builder()
                                    .content(message.getContent());

                    for (ToolCall call : message.getToolCalls()) {

                        ChatCompletionMessageFunctionToolCall.Function function =
                                ChatCompletionMessageFunctionToolCall.Function
                                        .builder()
                                        .name(call.getName())
                                        .arguments(call.getArgumentsJson())
                                        .build();

                        ChatCompletionMessageFunctionToolCall functionToolCall =
                                ChatCompletionMessageFunctionToolCall.builder()
                                        .id(call.getId())
                                        .function(function)
                                        .build();

                        assistantBuilder.addToolCall(functionToolCall);
                    }

                    builder.addMessage(assistantBuilder.build());
                    break;

                case "tool":
                    // 把 Java 工具执行结果作为 tool 消息交还模型
                    builder.addMessage(
                            ChatCompletionToolMessageParam.builder()
                                    .toolCallId(message.getToolCallId())
                                    .content(message.getContent())
                                    .build()
                    );
                    break;

                default:
                    throw new IllegalArgumentException(
                            "不支持的消息角色：" + message.getRole()
                    );
            }
        }

        // 将统一工具定义转换成 OpenAI Function Tool
        for (ToolDefinition tool : request.getTools()) {

            FunctionParameters.Builder parametersBuilder =
                    FunctionParameters.builder();

            for (Map.Entry<String, Object> entry
                    : tool.getParameters().entrySet()) {

                parametersBuilder.putAdditionalProperty(
                        entry.getKey(),
                        JsonValue.from(entry.getValue())
                );
            }

            FunctionDefinition definition =
                    FunctionDefinition.builder()
                            .name(tool.getName())
                            .description(tool.getDescription())
                            .parameters(parametersBuilder.build())
                            .build();

            builder.addTool(
                    ChatCompletionFunctionTool.builder()
                            .function(definition)
                            .build()
            );
        }

        // 请求模型，并统一处理 SDK 异常
        final ChatCompletion completion;

        try {
            completion = client.chat()
                    .completions()
                    .create(builder.build());

        } catch (Exception e) {

            // 将 SDK 异常转换为统一模型异常
            throw new ModelCallException(
                    "模型调用失败：" + modelName,
                    isRetryable(e),
                    e
            );
        }

        if (completion.choices().isEmpty()) {
            throw new IllegalStateException("模型没有返回有效结果");
        }

        var assistant = completion.choices().get(0).message();

        // 将模型返回的工具调用转换成统一对象
        List<ToolCall> toolCalls = new ArrayList<>();

        assistant.toolCalls().orElse(List.of()).forEach(call -> {

            var functionCall = call.asFunction();

            toolCalls.add(new ToolCall(
                    functionCall.id(),
                    functionCall.function().name(),
                    functionCall.function().arguments()
            ));
        });

        return new ModelResponse(
                assistant.content().orElse(""),
                toolCalls
        );
    }

    /**
     * 判断模型调用异常是否允许重试。
     * @param exception SDK 抛出的异常
     * @return true 表示允许重试
     */
    private boolean isRetryable(Exception exception) {

        // 网络 I/O 异常，通常可以重试
        if (exception instanceof OpenAIIoException
                || exception instanceof OpenAIRetryableException) {
            return true;
        }

        // HTTP 异常，根据状态码判断
        if (exception instanceof OpenAIServiceException serviceException) {

            final int statusCode = serviceException.statusCode();

            // 超时、冲突、限流和服务器错误允许重试
            // 408：请求超时，可以尝试重新请求。
            // 409：请求冲突，部分场景可以重试，但并非所有 409 都适合重试。
            // 429：请求过于频繁，可以等待一段时间再请求。
            // 500~599：服务器错误，通常可以尝试重试。
            return statusCode == 408
                    || statusCode == 409
                    || statusCode == 429
                    || (statusCode >= 500 && statusCode <= 599);
        }

        // 其他异常默认不重试
        return false;
    }

    @Override
    public String getModelName() {
        return modelName;
    }
}
