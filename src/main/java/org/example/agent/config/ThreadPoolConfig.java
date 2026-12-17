package org.example.agent.config;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 线程池配置
 * @since 2026/12/17
 */
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 项目线程池统一配置
 * @since 2026/12/17
 */
@Slf4j
@Configuration
public class ThreadPoolConfig {

    /**
     * Embedding 线程池核心线程数
     */
    private static final int EMBEDDING_CORE_POOL_SIZE = 6;

    /**
     * Embedding 线程池最大线程数
     */
    private static final int EMBEDDING_MAX_POOL_SIZE = 6;

    /**
     * Embedding 线程池任务队列容量
     */
    private static final int EMBEDDING_QUEUE_CAPACITY = 100;

    /**
     * 创建 Embedding 专用线程池。
     *
     * 使用固定线程数量，避免同时向 Embedding API
     * 发送过多请求。
     *
     * Spring 容器关闭时自动调用 shutdown()。
     */
    @Bean(name = "embeddingExecutor", destroyMethod = "shutdown")
    public ExecutorService embeddingExecutor() {

        // 自定义线程工厂，方便识别线程名称
        AtomicInteger threadNumber = new AtomicInteger(1);

        ThreadFactory threadFactory = runnable -> {
            Thread thread = new Thread(
                    runnable,
                    "embedding-" + threadNumber.getAndIncrement()
            );
            return thread;
        };

        // 创建原生 Java 线程池
        ThreadPoolExecutor executor = new ThreadPoolExecutor(
                EMBEDDING_CORE_POOL_SIZE,
                EMBEDDING_MAX_POOL_SIZE,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(EMBEDDING_QUEUE_CAPACITY),
                threadFactory,
                new ThreadPoolExecutor.CallerRunsPolicy()
        );

        log.info("Embedding 线程池初始化完成，核心线程数：{}，最大线程数：{}",
                EMBEDDING_CORE_POOL_SIZE,
                EMBEDDING_MAX_POOL_SIZE);

        return executor;
    }
}
