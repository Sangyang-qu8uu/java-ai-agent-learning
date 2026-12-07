package org.example.agent.openai;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.ChatModel;
import com.openai.models.chat.completions.ChatCompletion;
import com.openai.models.chat.completions.ChatCompletionCreateParams;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description openapi
 * @since 2026/12/7
 */
public class OpenAISdkClientDemo {

    public static void main(String[] args) {

        String apiKey = System.getenv("DEEPSEEK_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("DEEPSEEK_API_KEY 未配置");
        }

        // 1. 创建客户端
        OpenAIClient client = OpenAIOkHttpClient.builder()
                .apiKey(apiKey)
                .baseUrl("https://api.deepseek.com")
                .build();

        // 2. 构建请求参数
        ChatCompletionCreateParams params =
                ChatCompletionCreateParams.builder()
                        .model(ChatModel.of("deepseek-flash"))
                        .addUserMessage("你好，请介绍一下你自己。")
                        .build();

        // 3. 调用模型
        ChatCompletion completion =
                client.chat().completions().create(params);

        // 4. 获取模型回答
        String answer = completion.choices().get(0)
                .message()
                .content()
                .orElse("");

        System.out.println("DeepSeek 回复：");
        System.out.println(answer);
    }
}
