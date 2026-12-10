# 01 - LLM Basics

本章节主要学习大语言模型和 AI Agent 的基础知识，并通过 Java 项目逐步实践 Agent 的核心机制。

## 学习内容

### 1. LLM 和 Agent

- 什么是 LLM
- 什么是 AI Agent
- 普通大模型应用与 Agent 的区别

### 2. Agent 核心概念

- Tool（工具）
- Function Calling（函数调用）
- Planning（任务规划）
- Agent Loop（执行循环）
- Memory（记忆管理）

### 3. Java Agent 实践

- Java 接入不同模型 API
- 统一模型调用接口
- 多轮对话与会话隔离
- 摘要记忆与上下文管理
- ToolExecutor 工具执行

### 4. Agent 可靠性与安全性

- 模型调用异常处理
- 重试机制、指数退避与随机抖动
- 幂等性基础
- 并发控制基础
- 工具参数校验与权限控制
- Agent Loop 执行限制
- 工具执行审计
- Prompt Injection 防护

## 学习目标

理解大模型和 Agent 的基本工作原理，能够使用 Java 实现模型接入、对话记忆、工具调用和基本执行控制。

通过逐步实践，掌握 Agent 的可靠性与安全性设计，为后续学习 LangChain4j 和 Spring AI 打好基础。

## 详细学习笔记

本章节的详细知识点、Java 代码实践、JUnit 测试结果和后续计划记录在以下文档中：

### 第一阶段：LLM 和 Agent 基础

- [01 - LLM 和 Agent 基础](01-llm-and-agent.md)

主要内容：

- LLM 和 Agent 基础概念
- Function Calling 与 ToolExecutor
- ChatMemory 与多轮对话
- userId 和 conversationId 会话隔离
- SummaryMemory 与上下文管理

### 第二阶段：Agent 执行可靠性与并发基础

- [02 - Agent 执行可靠性与并发基础](02-agent-reliability.md)

主要内容：

- ModelCallException 统一异常
- 模型调用重试机制
- 指数退避与 Full Jitter
- 重试成功与重试耗尽测试
- CountDownLatch
- 会话级并发控制

### 第三阶段：Agent 安全性与工具执行边界

- [03 - Agent 安全性与工具执行边界](03-agent-security.md)

主要内容：

- UserContext 与身份认证基础
- Tool 参数安全校验
- Agent Loop 执行限制
- 工具执行审计日志
- Tool 幂等性
- ToolExecutor 健壮性
- Prompt Injection 防护

## 学习进度

### 第一阶段：LLM 和 Agent 基础

- [x] LLM 和 Agent 基础概念
- [x] Function Calling 与 ToolExecutor 基本流程
- [x] ChatMemory、会话隔离与 SummaryMemory 基础
- [x] Java 接入不同模型 API
- [ ] 自动生成摘要与历史消息自动裁剪
- [ ] 按完整工具调用轮次进行上下文裁剪

### 第二阶段：Agent 执行可靠性与并发基础

- [x] 模型异常处理与统一异常封装
- [x] 模型调用重试机制
- [x] 指数退避与 Full Jitter
- [x] 重试成功、重试耗尽测试
- [x] CountDownLatch 基础
- [x] 会话级并发控制
- [ ] 会话锁 Map 生命周期与清理策略
- [ ] 多 JVM 场景下的并发控制
- [ ] 真实
