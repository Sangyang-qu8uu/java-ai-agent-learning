package org.example.agent.exception;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 工具执行超时异常
 * @since 2026/12/7
 */
public class ToolExecutionTimeoutException extends RuntimeException {

    public ToolExecutionTimeoutException(String message) {
        super(message);
    }

    public ToolExecutionTimeoutException(String message, Throwable cause) {
        super(message, cause);
    }
}
