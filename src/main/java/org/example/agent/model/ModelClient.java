package org.example.agent.model;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 大模型统一调用接口
 * @since 2026/12/7
 */
public interface ModelClient {

    /**
     * 向大模型发送请求。
     *
     * @param request 统一模型请求
     * @return 统一模型响应
     */
    ModelResponse chat(ModelRequest request);

    /**
     * 获取模型名称。
     *
     * @return 模型名称
     */
    String getModelName();
}
