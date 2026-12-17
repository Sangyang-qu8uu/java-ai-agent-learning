package org.example.agent.constants;

import java.util.regex.Pattern;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description Agent 模块常量
 * @since 2026/12/17
 */
public class AgentConstants {

    /**
     * Agent Loop 最大执行轮数
     */
    public static final int MAX_TOOL_ROUNDS = 5;

    /**
     * Agent 最多允许请求模型的次数。
     * 5 轮工具调用后，额外保留 1 次模型请求生成最终回答。
     */
    public static final int MAX_MODEL_CALLS = 6;

    /**
     * 最大重试次数。
     * 不包含首次调用，3 表示最多调用模型 4 次。
     */
    public static final int MAX_RETRIES = 3;

    /**
     * 指数退避基础等待时间，单位：毫秒。
     */
    public static final long BASE_DELAY_MS = 1000;

    /**
     * 单次重试最大等待时间，单位：毫秒。
     */
    public static final long MAX_DELAY_MS = 30000;

    /**
     * Agent 一次任务允许执行的最大工具调用总次数。
     */
    public static final int MAX_TOTAL_TOOL_CALLS = 10;

    /**
     * Agent 单轮允许执行的最大工具调用数量。
     */
    public static final int MAX_SINGLE_ROUND_TOOL_CALLS = 3;


    /**
     * 工具参数 JSON 最大字符数，防止传入超大参数
     */
    public static final int MAX_ARGUMENTS_LENGTH = 10 * 1024;

    /**
     * 客户编号最大长度
     */
    public static final int MAX_CUSTOMER_ID_LENGTH = 32;

    /**
     * 默认工具执行超时时间，单位：毫秒。
     */
    public static final long DEFAULT_TOOL_TIMEOUT_MILLIS = 3000;

    /**
     * 当前学习项目使用的客户编号格式
     */
    public static final Pattern CUSTOMER_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{1,32}$");

}
