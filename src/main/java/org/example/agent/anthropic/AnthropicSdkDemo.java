package org.example.agent.anthropic;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.Model;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description AnthropicSdkDemo
 * @since 2026/12/7
 */
public class AnthropicSdkDemo {

    private static final Logger log = LoggerFactory.getLogger(AnthropicSdkDemo.class);

    public static void main(String[] args) {

        // 1. 创建 Anthropic 客户端
        String apiKey = System.getenv("ANTHROPIC_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "ANTHROPIC_API_KEY 未配置"
            );
        }

        AnthropicClient client = AnthropicOkHttpClient.builder()
                .apiKey(apiKey)
                .build();

        // 2. 构建请求参数
        MessageCreateParams params =
                MessageCreateParams.builder()
                        .model(Model.CLAUDE_OPUS_5_5)
                        .maxTokens(1024L)
                        .addUserMessage("你好，请介绍一下你自己。")
                        .build();

        // 3. 发送请求
        Message message = client.messages().create(params);

        // 4. 获取模型回复
        log.info("Claude 回复：");

        message.content().forEach(block ->
                block.text().ifPresent(textBlock ->
                        log.info(textBlock.text())
                )
        );
    }
}
