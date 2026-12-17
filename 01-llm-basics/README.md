# 01 - LLM Basics

本章节主要学习大语言模型和 AI Agent 的基础知识，并通过 Java 项目逐步实践 Agent 的核心机制。

## 学习内容

### 01. LLM 和 Agent

- 什么是 LLM
- 什么是 AI Agent
- 普通大模型应用与 Agent 的区别
- Tool、Function Calling、Planning、Agent Loop
- Memory 与多轮对话

### 02. Agent 可靠性与并发

- 模型调用异常处理
- 重试机制、指数退避与随机抖动
- 幂等性基础
- CountDownLatch 与会话级并发控制

### 03. Agent 安全性与工具执行边界

- 身份认证与权限校验
- Tool 参数安全校验
- Agent Loop 执行限制
- 工具执行审计日志
- Prompt Injection 基础防护

### 04. RAG 检索增强生成

- RAG 基础概念与整体流程
- Document Loader、Document、Chunk、Text Splitter
- Embedding 原理与 Qwen Embedding 接入
- 批量 Embedding 与线程池并发
- Vector Store 与 Retriever
- 余弦相似度和 Top-K 检索
- RAG Context 构建
- RAG 与 Agent 集成
- 检索效果与性能测试
- RAG 按需触发与 Agentic RAG（后续学习）

## 学习目标

理解大语言模型和 Agent 的基本工作原理，能够使用 Java 实现模型接入、工具调用、对话记忆、执行控制和 RAG 检索增强，为后续学习 LangChain4j 和 Spring AI 打好基础。

## 详细学习笔记

本章节的详细知识点、代码实践、测试结果和后续计划记录在：

- [01-llm-and-agent.md](./01-llm-and-agent.md)：LLM 和 Agent 基础
- [02-agent-reliability.md](./02-agent-reliability.md)：Agent 执行可靠性与并发基础
- [03-agent-security.md](./03-agent-security.md)：Agent 安全性与工具执行边界
- [04-rag.md](./04-rag.md)：RAG 检索增强生成与 Agent 集成


## 学习进度

- [x] LLM 和 Agent 基础概念
- [x] Function Calling 与 ToolExecutor 基本流程
- [x] ChatMemory、会话隔离与 SummaryMemory 基础
- [x] 模型异常处理与重试机制基础
- [x] 曾完成重试成功、重试耗尽专项测试（测试代码现已删除，结果作为历史记录保留）
- [x] CountDownLatch 与会话级并发控制基础
- [x] Agent 安全性与工具执行边界主要实践（专项测试代码现已删除）
- [x] RAG 文档加载、切分、Embedding、向量存储与检索
- [x] Qwen 真实 Embedding 接入与批量并发测试
- [x] RAG 与 Agent 执行流程集成
- [ ] RAG 按需触发与 Agentic RAG
- [ ] 接入持久化向量数据库
- [ ] RAG 检索评估与进一步优化

## 本章学习原则

先基于当前 Java 项目实现整体功能，再逐个深入理解原理、边界和测试。不急于引入当前阶段不需要的复杂框架或基础设施。

## 当前测试工程说明

当前测试工程已清理，之前的专项测试类均已删除，目前只保留：

- `AgentTest`
  - `testNormalMessage()`：调用 `agent.run("请介绍一下 Java AI Agent")`，用于验证 Agent 普通消息调用链路。

此前重试、安全、RAG 等专项测试的通过情况属于历史学习记录，不代表这些测试用例仍存在于当前工程中。当前保留的 `AgentTest.testNormalMessage()` 也不覆盖上述专项功能。
