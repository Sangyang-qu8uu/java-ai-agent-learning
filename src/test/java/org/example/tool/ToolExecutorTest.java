package org.example.tool;

import org.example.agent.exception.ToolExecutionTimeoutException;
import org.example.agent.model.ToolCall;
import org.example.agent.model.UserContext;
import org.example.agent.tool.CreditTool;
import org.example.agent.tool.ToolExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 工具执行器参数校验测试
 * @since 2026/12/7
 */
class ToolExecutorTest {

    private ToolExecutor toolExecutor;
    private final UserContext userContext = new UserContext("1001");
    @BeforeEach
    void setUp() {
        // 每个测试方法执行前，创建独立的工具执行器
        toolExecutor = new ToolExecutor(new CreditTool());
    }

    /**
     * 测试正常的授信查询。
     */
    @Test
    void testExecuteSuccess() {

        final ToolCall toolCall = new ToolCall(
                "call-001",
                "queryCredit",
                "{\"customerId\":\"1001\"}"
        );

        final String result = toolExecutor.execute(toolCall,userContext);

        assertEquals("客户1001的授信额度为50万元", result);
    }

    /**
     * 测试工具调用对象为空。
     */
    @Test
    void testExecuteWithNullToolCall() {

        assertThrows(
                IllegalArgumentException.class,
                () -> toolExecutor.execute(null,userContext)
        );
    }

    /**
     * 测试 JSON 格式错误。
     */
    @Test
    void testExecuteWithInvalidJson() {

        final ToolCall toolCall = new ToolCall(
                "call-002",
                "queryCredit",
                "{invalid}"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> toolExecutor.execute(toolCall,userContext)
        );
    }

    /**
     * 测试 customerId 类型错误。
     */
    @Test
    void testExecuteWithInvalidCustomerIdType() {

        final ToolCall toolCall = new ToolCall(
                "call-003",
                "queryCredit",
                "{\"customerId\":123456}"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> toolExecutor.execute(toolCall,userContext)
        );
    }


    /**
     * 测试 JSON 根节点不是对象。
     */
    @Test
    void testExecuteWithNonObjectJson() {

        final ToolCall toolCall = new ToolCall(
                "call-004",
                "queryCredit",
                "[\"1001\"]"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> toolExecutor.execute(toolCall,userContext)
        );
    }

    /**
     * 测试缺少必填参数。
     */
    @Test
    void testExecuteWithoutCustomerId() {

        final ToolCall toolCall = new ToolCall(
                "call-005",
                "queryCredit",
                "{}"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> toolExecutor.execute(toolCall,userContext)
        );
    }

    /**
     * 测试 customerId 为空字符串。
     */
    @Test
    void testExecuteWithEmptyCustomerId() {

        final ToolCall toolCall = new ToolCall(
                "call-006",
                "queryCredit",
                "{\"customerId\":\"   \"}"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> toolExecutor.execute(toolCall,userContext)
        );
    }

    /**
     * 测试传入未定义的参数。
     */
    @Test
    void testExecuteWithUnknownParameter() {

        final ToolCall toolCall = new ToolCall(
                "call-007",
                "queryCredit",
                "{\"customerId\":\"1001\",\"isAdmin\":true}"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> toolExecutor.execute(toolCall,userContext)
        );
    }

    /**
     * 测试不支持的工具名称。
     */
    @Test
    void testExecuteWithUnknownTool() {

        final ToolCall toolCall = new ToolCall(
                "call-008",
                "unknownTool",
                "{\"customerId\":\"1001\"}"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> toolExecutor.execute(toolCall,userContext)
        );
    }


    /**
     * 测试 customerId 超过最大长度。
     */
    @Test
    void testExecuteWithTooLongCustomerId() {

        // 构造超过32位的客户编号
        String customerId = "a".repeat(33);

        final ToolCall toolCall = new ToolCall(
                "call-009",
                "queryCredit",
                "{\"customerId\":\"" + customerId + "\"}"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> toolExecutor.execute(toolCall, userContext)
        );
    }

    /**
     * 测试 customerId 包含非法特殊字符。
     */
    @Test
    void testExecuteWithInvalidCustomerIdFormat() {

        final ToolCall toolCall = new ToolCall(
                "call-010",
                "queryCredit",
                "{\"customerId\":\"1001@abc\"}"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> toolExecutor.execute(toolCall, userContext)
        );
    }

    /**
     * 测试工具参数 JSON 超过最大长度。
     */
    @Test
    void testExecuteWithTooLongArgumentsJson() {

        // 构造超过10KB的JSON字符串
        String argumentsJson = "{\"customerId\":\""
                + "a".repeat(10 * 1024)
                + "\"}";

        final ToolCall toolCall = new ToolCall(
                "call-011",
                "queryCredit",
                argumentsJson
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> toolExecutor.execute(toolCall, userContext)
        );
    }
    /**
     * 测试用户无权查询其他客户时，权限异常能够向上传递。
     */
    @Test
    public void testPermissionExceptionPropagates() {

        CreditTool creditTool = new CreditTool();
        ToolExecutor toolExecutor = new ToolExecutor(creditTool);

        ToolCall toolCall = new ToolCall(
                "call-001",
                "queryCredit",
                "{\"customerId\":\"user-B\"}"
        );

        UserContext userContext = new UserContext("user-A");

        assertThrows(
                SecurityException.class,
                () -> toolExecutor.execute(toolCall, userContext)
        );
    }


    /**
     * 测试工具执行超过指定时间后触发超时异常。
     */
    @Test
    public void testToolExecutionTimeout() {

        // 1. 创建模拟耗时工具
        CreditTool slowCreditTool = new CreditTool() {
            @Override
            public String queryCredit(String customerId, UserContext userContext) {

                try {
                    // 模拟业务执行需要 500 毫秒
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    // 响应线程中断请求
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("工具执行被中断", e);
                }

                return super.queryCredit(customerId, userContext);
            }
        };

        // 2. 设置工具超时时间为 100 毫秒
        try (ToolExecutor toolExecutor = new ToolExecutor(slowCreditTool, 100)) {

            // 3. 创建工具调用
            ToolCall toolCall = new ToolCall(
                    "call-1",
                    "queryCredit",
                    "{\"customerId\":\"user-001\"}"
            );

            // 4. 执行工具，预期发生超时异常
            assertThrows(
                    ToolExecutionTimeoutException.class,
                    () -> toolExecutor.execute(
                            toolCall,
                            new UserContext("user-001")
                    )
            );
        }
    }
}
