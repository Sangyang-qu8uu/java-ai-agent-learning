package org.example.agent;

import org.example.agent.core.Agent;
import org.example.agent.model.ModelClient;
import org.example.agent.model.client.ClaudeModelClient;
import org.example.agent.model.client.DeepSeekModelClient;
import org.example.agent.model.client.QwenModelClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description Agent 项目启动入口
 * @since 2026/12/7
 */
public class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    public static void main(String[] args) {

        // 默认使用 DeepSeek
        String provider = args.length > 0
                ? args[0]
                : "deepseek";

        System.out.println("当前选择的厂商：" + provider);

        ModelClient modelClient;

        // 根据厂商选择对应的模型实现
        switch (provider.toLowerCase()) {

            case "deepseek":
                modelClient = new DeepSeekModelClient();
                break;

            case "qwen":
                modelClient = new QwenModelClient();
                break;

            case "claude":
                modelClient = new ClaudeModelClient();
                break;

            default:
                throw new IllegalArgumentException(
                        "不支持的模型：" + provider
                );
        }

        // 将具体模型实现注入 Agent
        Agent agent = new Agent(modelClient);

        // 执行用户任务
        log.info(agent.run("请介绍一下 Java AI Agent"));
    }
}
