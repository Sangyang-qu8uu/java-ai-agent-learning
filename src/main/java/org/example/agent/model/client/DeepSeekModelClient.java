package org.example.agent.model.client;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import org.springframework.stereotype.Service;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description DeepSeek 模型客户端
 * @since 2026/12/7
 */
@Service
public class DeepSeekModelClient extends OpenAICompatibleModelClient {

    public DeepSeekModelClient() {
        super(createClient(), "deepseek-flash");
    }

    /**
     * 创建 DeepSeek 客户端。
     *
     * @return OpenAI 兼容客户端
     */
    private static OpenAIClient createClient() {

        String apiKey = System.getenv("DEEPSEEK_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("未配置 DEEPSEEK_API_KEY");
        }

        return OpenAIOkHttpClient.builder()
                .apiKey(apiKey)
                .baseUrl("https://api.deepseek.com")
                //关闭SDK自动重试，统一让Agent 管理重试
                .maxRetries(0)
                .build();
    }
}
