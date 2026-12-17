package org.example.agent.model.client;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import org.springframework.stereotype.Service;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description Qwen 模型客户端
 * @since 2026/12/7
 */
@Service
public class QwenModelClient extends OpenAICompatibleModelClient {

    public QwenModelClient() {
        super(createClient(), "qwen4-max");
    }

    /**
     * 创建 Qwen 客户端。
     *
     * @return OpenAI 兼容客户端
     */
    private static OpenAIClient createClient() {

        String apiKey = System.getenv("DASHSCOPE_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("未配置 DASHSCOPE_API_KEY");
        }

        return OpenAIOkHttpClient.builder()
                .apiKey(apiKey)
                .baseUrl("https://dashscope.aliyuncs.com/compatible-mode/v1")
                //关闭SDK自动重试，统一让Agent 管理重试
                .maxRetries(0)
                .build();
    }
}
