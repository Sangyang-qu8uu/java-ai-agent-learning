package org.example.agent.openai;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.ChatModel;
import com.openai.models.chat.completions.ChatCompletion;
import com.openai.models.chat.completions.ChatCompletionCreateParams;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description openapi
 * @since 2026/12/7
 */
public class OpenAISdkClientDemo {

    // 创建日志对象
    private static final Logger log =
            LoggerFactory.getLogger(OpenAISdkClientDemo.class);

    public static void main(String[] args) {

        // 获取 API Key
        final String apiKey = System.getenv("DEEPSEEK_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            log.error("DEEPSEEK_API_KEY 未配置");
            throw new IllegalStateException("DEEPSEEK_API_KEY 未配置");
        }

        // 1. 创建客户端
        final OpenAIClient client = OpenAIOkHttpClient.builder()
                .apiKey(apiKey)
                .baseUrl("https://api.deepseek.com")
                .build();

        log.info("DeepSeek 客户端初始化成功");

        // 2. 构建请求参数
        final ChatCompletionCreateParams params =
                ChatCompletionCreateParams.builder()
                        .model(ChatModel.of("deepseek-flash"))
                        .addUserMessage("你好，请介绍一下你自己。")
                        .build();

        try {
            // 3. 调用模型
            log.info("开始调用 DeepSeek 模型");

            final ChatCompletion completion =
                    client.chat().completions().create(params);

            // 4. 获取模型回答
            final String answer = completion.choices().get(0)
                    .message()
                    .content()
                    .orElse("");

            log.info("DeepSeek 模型调用成功");

            // 示例程序需要查看模型回答，因此输出回答
            log.info("DeepSeek 回复：\n{}", answer);

        } catch (Exception e) {

            // 记录模型调用异常，并保留异常堆栈
            log.error("DeepSeek 模型调用失败", e);

            throw e;
        }
    }
}
