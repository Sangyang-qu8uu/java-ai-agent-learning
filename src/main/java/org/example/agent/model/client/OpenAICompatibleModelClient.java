package org.example.agent.model.client;

import com.openai.client.OpenAIClient;
import com.openai.core.JsonValue;
import com.openai.models.ChatModel;
import com.openai.models.FunctionDefinition;
import com.openai.models.FunctionParameters;
import com.openai.models.chat.completions.*;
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

        // 请求模型
        var completion = client.chat()
                .completions()
                .create(builder.build());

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

    @Override
    public String getModelName() {
        return modelName;
    }
}
