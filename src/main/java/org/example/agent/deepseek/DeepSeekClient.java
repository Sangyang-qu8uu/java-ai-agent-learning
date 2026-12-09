package org.example.agent.deepseek;


import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;


/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 模拟调用
 * @since 2026/12/7
 */
public class DeepSeekClient {
    // 创建日志对象
    private static final Logger log = LoggerFactory.getLogger(DeepSeekClient.class);
    private static final String API_URL =
            "https://api.deepseek.com/chat/completions";

    private static final String MODEL = "deepseek-flash";

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(20))
            .build();

    public static void main(String[] args) {

        try {
            String answer = chat("你好，请介绍一下你自己。");

            log.info("DeepSeek 回复：\n {}",answer);
        } catch (Exception e) {
            log.error("DeepSeek 调用失败：{}", e.getMessage());
        }
    }

    public static String chat(String question) throws Exception {

        // 1. 读取 API Key
        String apiKey = System.getenv("DEEPSEEK_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("DEEPSEEK_API_KEY 未配置");
        }

        // 2. 构建请求参数
        Map<String, Object> requestBody = Map.of(
                "model", MODEL,
                "messages", List.of(
                        Map.of(
                                "role", "system",
                                "content", "You are a helpful assistant."
                        ),
                        Map.of(
                                "role", "user",
                                "content", question
                        )
                ),
                "thinking", Map.of("type", "enabled"),
                "reasoning_effort", "high",
                "stream", false
        );

        // 3. Java 对象转换为 JSON
        String jsonBody = MAPPER.writeValueAsString(requestBody);

        // 4. 构建 HTTP 请求
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .timeout(Duration.ofSeconds(120))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        // 5. 发送请求
        HttpResponse<String> response = CLIENT.send(
                request,
                HttpResponse.BodyHandlers.ofString()
        );

        // 6. HTTP 状态码校验
        if (response.statusCode() != 200) {
            throw new IllegalStateException(
                    "HTTP 请求失败，状态码：" + response.statusCode()
                            + "，响应：" + response.body()
            );
        }

        // 7. 解析 JSON
        JsonNode responseJson = MAPPER.readTree(response.body());

        // 8. 业务响应校验
        JsonNode choices = responseJson.path("choices");

        if (!choices.isArray() || choices.isEmpty()) {
            throw new IllegalStateException("模型没有返回有效回答");
        }

        JsonNode contentNode = choices.get(0)
                .path("message")
                .path("content");

        if (!contentNode.isTextual() || contentNode.asText().isBlank()) {
            throw new IllegalStateException("模型返回内容为空或格式异常");
        }

        return contentNode.asText();
    }
}

