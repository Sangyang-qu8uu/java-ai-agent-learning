package org.example.agent.model;

import java.time.LocalDateTime;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 工具执行审计记录
 * @since 2026/12/7
 */
public class ToolAuditRecord {

    /** 当前操作用户 ID */
    private final String userId;

    /** 工具名称 */
    private final String toolName;

    /** 工具调用 ID */
    private final String toolCallId;

    /** 工具执行状态 */
    private final String status;

    /** 工具执行开始时间 */
    private final LocalDateTime startTime;

    /** 工具执行结束时间 */
    private final LocalDateTime endTime;

    /** 执行失败原因 */
    private final String errorMessage;

    public ToolAuditRecord(String userId,
                           String toolName,
                           String toolCallId,
                           String status,
                           LocalDateTime startTime,
                           LocalDateTime endTime,
                           String errorMessage) {
        this.userId = userId;
        this.toolName = toolName;
        this.toolCallId = toolCallId;
        this.status = status;
        this.startTime = startTime;
        this.endTime = endTime;
        this.errorMessage = errorMessage;
    }

    public String getUserId() {
        return userId;
    }

    public String getToolName() {
        return toolName;
    }

    public String getToolCallId() {
        return toolCallId;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
