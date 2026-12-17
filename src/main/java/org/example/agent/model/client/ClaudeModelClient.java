package org.example.agent.model.client;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.Model;
import com.anthropic.models.messages.TextBlock;
import org.example.agent.model.ModelClient;
import org.example.agent.model.ModelRequest;
import org.example.agent.model.ModelResponse;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description Claude 原生模型客户端
 * @since 2026/12/7
 */
@Service
public class ClaudeModelClient implements ModelClient {

    private final AnthropicClient client;
    private final String modelName;

    public ClaudeModelClient() {
        this(
                AnthropicOkHttpClient.builder()
                        // 从环境变量 ANTHROPIC_API_KEY 读取密钥
                        .fromEnv()
                        // 关闭 SDK 自动重试，由 Agent 统一管理
                        .maxRetries(0)
                        .build(),
                "claude-sonnet-4-5"
        );
    }

    public ClaudeModelClient(AnthropicClient client, String modelName) {
        this.client = client;
        this.modelName = modelName;
    }

    /**
     * 请求 Claude 模型。
     *
     * @param request 统一模型请求
     * @return 统一模型响应
     */
    @Override
    public ModelResponse chat(ModelRequest request) {

        // 当前暂不支持 Claude 工具调用
        if (!request.getTools().isEmpty()) {
            throw new UnsupportedOperationException(
                    "Claude Function Calling 尚未实现");
        }

        MessageCreateParams.Builder builder =
                MessageCreateParams.builder()
                        .model(Model.of(modelName))
                        .maxTokens(2048L)
                        .addUserMessage(request.getUserMessage());

        if (request.getSystemPrompt() != null
                && !request.getSystemPrompt().isBlank()) {
            builder.system(request.getSystemPrompt());
        }

        Message message = client.messages().create(builder.build());

        // 提取 Claude 返回的文本
        String content = message.content().stream()
                .flatMap(block -> block.text().stream())
                .map(TextBlock::text)
                .collect(Collectors.joining());

        return new ModelResponse(content, List.of());
    }

    @Override
    public String getModelName() {
        return modelName;
    }
}
