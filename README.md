# Java AI Agent Learning

以 Java 为主线，从零开始学习大语言模型与 AI Agent，记录学习笔记、代码实践、测试验证和项目总结。

本项目采用循序渐进的方式学习 AI Agent 的核心原理，优先通过 Java 原生代码理解底层机制，再逐步学习 Spring AI、LangChain4j 等框架。

## 学习目标

- 掌握大语言模型 API 的调用。
- 掌握 Prompt 提示词工程。
- 理解 Spring AI 的基本使用。
- 理解 Function Calling 和工具调用机制。
- 掌握 AI Agent 的核心原理和执行流程。
- 理解 Memory、RAG 和上下文管理。
- 掌握 Agent 工作流与任务规划。
- 使用 Java 完成一个综合 AI Agent 项目。

## 技术栈

| 技术 | 用途 |
|---|---|
| Java | 主要开发语言 |
| Maven | 项目构建与依赖管理 |
| Spring Boot | Java 应用开发 |
| Spring AI | AI 应用开发框架 |
| MySQL | 数据持久化 |
| Redis | 缓存与后续并发实践 |
| Python | 辅助学习与实验 |

## 学习路线

| 阶段 | 学习内容 | 状态 |
|---|---|---|
| 01 | LLM 大模型基础 | 学习中 |
| 02 | 模型 API 与 Prompt | 待学习 |
| 03 | Spring AI | 待学习 |
| 04 | Function Calling | 待系统学习 |
| 05 | Agent 核心原理 | 学习中 |
| 06 | Memory 与 RAG | 部分基础已学习 |
| 07 | Agent 工作流 | 待学习 |
| 08 | 综合项目实战 | 待学习 |

## 学习章节

### 01 - LLM Basics

学习大语言模型、Agent 核心机制以及 Java 原生 Agent 实践。

详细内容：

- [第一章学习说明](01-llm-basics/README.md)
- [01 - LLM 和 Agent 基础](01-llm-basics/01-llm-and-agent.md)
- [02 - Agent 执行可靠性与并发基础](01-llm-basics/02-agent-reliability.md)
- [03 - Agent 安全性与工具执行边界](01-llm-basics/03-agent-security.md)

## 项目实践

当前主要围绕 Java 原生 Agent 实现开展实践，逐步完成：

- 统一模型调用接口 ModelClient。
- 接入不同模型厂商 API。
- Function Calling 与 ToolExecutor。
- ChatMemory 与多轮对话。
- userId 和 conversationId 会话隔离。
- SummaryMemory 与上下文管理。
- 模型调用异常处理与重试机制。
- 会话级并发控制。
- Tool 参数安全校验与权限控制。
- Agent Loop 执行限制。
- 工具执行审计日志。
- Tool 幂等性与安全边界完善。

## 学习记录

持续更新中。

每个学习章节独立维护详细 Markdown 文档，记录：

- 核心知识点与原理。
- Java 代码实现。
- JUnit 测试与验证结果。
- 实践中遇到的问题及解决方案。
- 已完成内容与待学习任务。

## 学习原则

1. 优先理解底层原理，再学习相关框架。
2. 先完成当前阶段的功能实现，再逐个深入研究。
3. 每个功能都尽可能通过 JUnit 测试验证。
4. 不为了架构设计而引入暂时不需要的复杂技术。
5. 持续积累实践经验，最终独立完成一个完整的 Java AI Agent 项目。
