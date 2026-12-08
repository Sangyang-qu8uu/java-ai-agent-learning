01 - LLM Basics

本章节主要学习大语言模型和 AI Agent 的基础知识，并通过 Java 项目逐步实践 Agent 的核心机制。

学习内容

01. LLM 和 Agent

- 什么是 LLM
- 什么是 AI Agent
- 普通大模型应用与 Agent 的区别

02. Agent 核心概念

- Tool（工具）
- Function Calling（函数调用）
- Planning（任务规划）
- Agent Loop（执行循环）
- Memory（记忆管理）

03. Java Agent 实践

- Java 接入不同模型 API
- 统一模型调用接口
- 多轮对话与会话隔离
- 摘要记忆与上下文管理
- ToolExecutor 工具执行

04. Agent 可靠性与安全性

- 模型调用异常处理
- 重试机制、指数退避与随机抖动
- 幂等性基础
- 并发控制基础
- 工具参数校验与权限控制
- Agent Loop 执行限制

学习目标

理解大模型和 Agent 的基本工作原理，能够使用 Java 实现模型接入、对话记忆、工具调用和基本执行控制，为后续学习 LangChain4j 和 Spring AI 打好基础。

详细学习笔记

本章节的详细知识点、代码实践、测试结果和后续计划记录在：

- 01-llm-and-agent.md

学习进度

- LLM 和 Agent 基础概念
- Function Calling 与 ToolExecutor 基本流程
- ChatMemory、会话隔离与 SummaryMemory 基础
- 模型异常处理与重试机制基础
- 重试成功、重试耗尽测试
- CountDownLatch 与会话级并发控制基础
- Agent 安全性控制
- ToolExecutor 健壮性完善
- Agent Loop 终止条件完善
