package org.example.agent.exception;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 统一模型调用异常
 * @since 2026/12/8
 */
public class ModelCallException extends RuntimeException {

    /**
     * 是否允许重试。
     */
    private final boolean retryable;

    /**
     * 构造模型调用异常。
     *
     * @param message 异常描述
     * @param retryable 是否允许重试
     * @param cause 原始异常
     */
    public ModelCallException(String message, boolean retryable, Throwable cause) {
        super(message, cause);
        this.retryable = retryable;
    }

    /**
     * 判断当前异常是否允许重试。
     *
     * @return true 表示允许重试
     */
    public boolean isRetryable() {
        return retryable;
    }
}
