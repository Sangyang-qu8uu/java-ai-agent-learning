package org.example.agent.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 工具执行线程池配置
 * @since 2026/12/17
 */
@Configuration
public class ToolExecutorConfig {

    /**
     * 创建工具执行线程池，由 Spring 管理生命周期。
     *
     * @return 工具执行线程池
     */
    @Bean(destroyMethod = "shutdownNow")
    public ExecutorService toolExecutorService() {
        return Executors.newFixedThreadPool(4);
    }
}
