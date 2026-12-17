# Java AI Agent 技术实践手册

> 文档定位：Java AI Agent 学习与企业技术知识库  
> 适用场景：Agent 开发、RAG 检索、技术学习、项目实践  
> 当前版本：1.0  
> 更新时间：2026-12-17

---

# 第一章：Java AI Agent 基础知识

## 1.1 什么是 AI Agent？

AI Agent（人工智能智能体）是一种能够理解用户目标、感知当前环境、进行任务决策，并通过调用工具完成任务的智能系统。

传统的大语言模型（LLM）主要负责理解输入和生成内容，而 Agent 在此基础上增加了任务执行能力。

例如，用户提出：

“帮我查询今天的天气，并根据天气给出出行建议。”

一个普通 LLM 可以根据已有知识生成天气相关建议，但它无法保证获取实时天气。

Agent 则可以：

1. 理解用户的需求。
2. 判断是否需要调用天气查询工具。
3. 生成工具调用请求。
4. 执行天气查询工具。
5. 获取工具执行结果。
6. 将结果交给 LLM。
7. 生成最终回答。

因此，Agent 不只是一个聊天机器人，而是一个能够组织和执行任务的系统。

## 1.2 Agent 的核心组成

一个典型的 AI Agent 包含以下几个部分：

### LLM（Large Language Model）

LLM 是大语言模型，负责理解用户输入、分析上下文、生成自然语言回答，以及根据需要生成结构化的工具调用请求。

在 Agent 中，LLM 通常承担决策和内容生成的职责。

### Tool（工具）

Tool 是 Agent 调用外部能力的接口。

常见工具包括：

- 天气查询。
- 数据库查询。
- HTTP 接口调用。
- 文件读取。
- 业务系统操作。
- 数学计算。

LLM 通常只负责提出工具调用请求，真正的工具执行由 Java 程序完成。

### Memory（记忆）

Memory 用于保存 Agent 的历史交互信息，使 Agent 能够在多轮对话中理解之前的上下文。

例如：

用户：我叫张三。

用户：我刚才叫什么？

如果系统保存了之前的对话，Agent 就可以根据历史信息回答。

常见实现包括：

- ChatMemory：保存原始对话记录。
- SummaryMemory：将较早的对话压缩为摘要。
- 长期记忆：将需要长期保留的信息存储在持久化系统中。

### Planning（任务规划）

Planning 是 Agent 根据用户目标组织任务步骤的能力。

例如，用户要求分析一份文件并生成报告，Agent 可以将任务拆分为：

1. 读取文件。
2. 提取关键信息。
3. 分析数据。
4. 生成报告。

### Agent Loop（执行循环）

Agent Loop 是 Agent 执行任务的核心流程。

典型过程：

1. 将用户输入和上下文发送给 LLM。
2. 判断 LLM 是否返回工具调用。
3. 如果存在工具调用，执行对应工具。
4. 将工具结果追加到消息历史。
5. 再次请求 LLM。
6. 如果没有新的工具调用，则返回最终回答。

Agent Loop 使模型能够通过多轮交互逐步完成任务。

## 1.3 Agent 与普通 LLM 的区别

| 对比维度 | 普通 LLM | AI Agent |
|---|---|---|
| 核心能力 | 理解和生成文本 | 理解、决策和执行 |
| 工具调用 | 通常不直接执行 | 可以组织工具调用 |
| 多轮执行 | 以对话为主 | 可以形成执行循环 |
| 外部系统交互 | 需要业务程序集成 | 可以通过 Tool 实现 |
| 任务规划 | 主要生成文本计划 | 可以将计划转化为实际操作 |

面试回答：

Agent 是一种能够理解用户目标、进行任务决策，并通过调用外部工具完成任务的智能系统。它通常由 LLM、Tool、Memory 和 Agent Loop 等部分组成。LLM 负责理解和决策，Tool 负责执行外部操作，Memory 负责维护上下文，Agent Loop 负责组织多轮执行。

---

# 第二章：LLM 与模型调用

## 2.1 什么是 LLM？

LLM（Large Language Model）即大语言模型。

它通过大量文本数据训练，能够理解自然语言、生成文本、总结内容、提取信息和完成一定程度的推理任务。

常见模型服务包括：

- DeepSeek。
- Qwen。
- Claude。
- GPT 系列模型。

不同模型在能力、上下文长度、响应速度、价格和接口协议方面可能存在差异。

## 2.2 模型调用的基本流程

Java Agent 通常通过 HTTP API 或模型 SDK 调用远程模型。

基本流程：

1. Java 程序准备消息列表。
2. 构造模型请求。
3. 发送 HTTP 请求。
4. 模型服务执行推理。
5. 返回文本或工具调用结果。
6. Java 程序解析响应。

在项目中，可以定义统一的 ModelClient 接口，屏蔽不同模型厂商的调用差异。

例如：

```java
public interface ModelClient {

    /**
     * 调用大语言模型
     *
     * @param request 模型请求
     * @return 模型响应
     */
    ModelResponse chat(ModelRequest request);
}
```

不同厂商分别实现该接口：

- DeepSeekModelClient
- QwenModelClient
- ClaudeModelClient

这样 Agent 不需要直接依赖某一个具体模型厂商。

## 2.3 为什么需要统一 ModelClient？

如果 Agent 直接调用某个厂商的 SDK，后续切换模型时就需要修改 Agent 内部代码。

通过统一接口，可以将模型调用逻辑和 Agent 执行逻辑解耦。

例如：

```text
                 Agent
                   |
              ModelClient
                   |
        +----------+----------+
        |          |          |
     DeepSeek     Qwen      Claude
```

Agent 只依赖统一接口，具体使用哪个模型由调用方或模型工厂决定。

## 2.4 动态模型选择

在实际业务中，不同任务可能需要使用不同模型。

例如：

- 普通对话使用成本较低的模型。
- 复杂分析使用推理能力更强的模型。
- 特定业务使用经过验证的指定模型。

可以通过 ModelClientFactory 根据模型标识选择客户端。

本项目采用 Spring 管理多个 ModelClient 实现，并通过工厂统一获取。

设计时需要注意：

Spring 中的 Agent 通常是单例 Bean。如果每个请求使用不同模型，不能把当前请求使用的 ModelClient 保存到 Agent 的共享成员变量中。

更合适的做法是：

1. 调用方传入模型标识。
2. Factory 获取对应 ModelClient。
3. 创建本次请求独立的 AgentContext。
4. 将 ModelClient 放入 AgentContext。
5. 在本次请求执行过程中使用该客户端。

这样可以避免多个并发请求之间出现模型客户端串用的问题。

## 2.5 模型调用失败与重试

远程模型服务可能出现：

- 网络超时。
- 服务暂时不可用。
- 请求频率限制。
- 服务端内部错误。

可以在模型调用层实现有限次数的重试。

常见策略包括：

- 指数退避。
- Full Jitter 随机退避。
- 区分可重试异常与不可重试异常。

需要特别注意：

重试应该针对失败的模型调用，而不是简单地重新执行整个 Agent 流程。

如果整个 Agent 流程已经执行过数据库写入、订单创建等工具操作，直接重放整个流程可能产生重复副作用。

---

# 第三章：Function Calling 与 Tool 执行

## 3.1 什么是 Function Calling？

Function Calling 是模型通过结构化数据提出工具调用请求的机制。

模型通常会返回：

- 工具名称。
- 工具参数。
- 工具调用 ID。

例如，用户询问：

“帮我计算 100 加 200。”

模型可能返回类似的结构：

```json
{
  "name": "calculator",
  "arguments": {
    "a": 100,
    "b": 200
  }
}
```

这里需要注意：

Function Calling 并不意味着 LLM 真正执行了 Java 方法。

LLM 只是生成工具调用请求，真正的执行由 Java 程序负责。

## 3.2 Tool 执行流程

```text
用户提出问题
     |
     v
Agent 调用 LLM
     |
     v
LLM 返回工具调用请求
     |
     v
Java 解析工具名称和参数
     |
     v
ToolExecutor 查找并执行工具
     |
     v
返回工具执行结果
     |
     v
Agent 将结果交给 LLM
     |
     v
LLM 生成最终回答
```

## 3.3 ToolExecutor 的职责

ToolExecutor 是工具执行入口，主要负责：

1. 根据工具名称查找工具。
2. 解析工具参数。
3. 调用对应工具。
4. 获取执行结果。
5. 将结果返回 Agent。

工具执行过程需要考虑参数解析、异常处理、执行超时和执行记录等问题。

## 3.4 工具调用与模型决策的区别

一个常见面试问题：

Function Calling 是不是模型直接调用 Java 方法？

不是。

模型只负责生成结构化的工具调用请求，Java 应用负责解析请求、查找工具并执行方法。

这种设计可以让模型负责自然语言理解和决策，让业务程序负责真正的执行。

---

# 第四章：Memory 记忆管理

## 4.1 为什么 Agent 需要 Memory？

LLM 的每次调用通常都需要通过请求消息提供当前所需的上下文。

如果不保存历史对话，多轮交互时模型就无法可靠地理解之前发生的事情。

例如：

用户：我正在开发一个 Java AI Agent 项目。

用户：它应该如何实现记忆功能？

第二个问题中的“它”需要结合第一轮对话理解。

因此，需要通过 Memory 保存和管理历史消息。

## 4.2 ChatMemory

ChatMemory 用于保存原始对话消息。

常见消息包括：

- SystemMessage。
- UserMessage。
- AssistantMessage。
- ToolMessage。

可以根据 userId 和 conversationId 隔离不同用户和不同会话。

例如：

```text
user-001
  |
  +-- conversation-001
  |      |
  |      +-- UserMessage
  |      +-- AssistantMessage
  |
  +-- conversation-002
         |
         +-- UserMessage
         +-- AssistantMessage
```

这种结构可以避免不同用户的对话历史互相混淆。

## 4.3 上下文窗口管理

大语言模型存在上下文窗口限制。

如果一直将所有历史消息传给模型，可能导致：

- Token 数量不断增加。
- 请求成本上升。
- 响应速度下降。
- 超出模型上下文限制。

常见解决方案：

1. 只保留最近若干轮原始对话。
2. 对较早的对话生成摘要。
3. 将摘要和最近对话一起发送给模型。

## 4.4 SummaryMemory

SummaryMemory 用于保存历史对话摘要。

例如，原始对话：

用户：我使用 Java 开发 Agent。
用户：目前已经实现 DeepSeek 模型调用。
用户：现在准备实现 RAG。
用户：后续希望接入 Milvus。

可以压缩成：

“用户正在使用 Java 开发 AI Agent，已实现 DeepSeek 模型调用，目前正在开发 RAG，后续计划接入 Milvus。”

摘要能够减少上下文占用，同时保留重要信息。

需要注意：

摘要生成成功后才能安全地裁剪对应的原始历史消息。如果摘要生成失败，应保留原始记录，避免丢失对话信息。

---

# 第五章：RAG 检索增强生成

## 5.1 什么是 RAG？

RAG（Retrieval-Augmented Generation）即检索增强生成。

它通过从外部知识库检索相关资料，将检索结果作为上下文提供给大语言模型，使模型能够基于外部知识回答问题。

RAG 可以缓解模型知识过时、缺少内部业务知识等问题。

例如：

企业内部有一份 Java 技术规范文档。

用户询问：

“我们项目中 Agent 如何处理模型调用失败？”

如果直接让 LLM 回答，模型只能根据已有训练知识和当前 Prompt 作答。

如果使用 RAG，系统可以：

1. 从企业知识库中检索模型调用重试相关内容。
2. 将检索结果交给 LLM。
3. 让 LLM 根据检索资料组织答案。

## 5.2 RAG 的整体架构

RAG 分为两个阶段：

### 阶段一：知识库构建

```text
原始文档
   |
   v
Document Loader
   |
   v
Text Splitter
   |
   v
Chunk
   |
   v
Embedding Model
   |
   v
Vector Store
```

这个阶段负责将原始文档处理成可检索的向量数据。

### 阶段二：用户查询

```text
用户问题
   |
   v
Query Embedding
   |
   v
Retriever
   |
   v
Top-K Chunks
   |
   v
Prompt Augmentation
   |
   v
LLM
   |
   v
最终回答
```

## 5.3 Document 文档对象

Document 表示原始文档。

常见字段：

| 字段 | 作用 |
|---|---|
| id | 文档唯一标识 |
| content | 文档内容 |
| metadata | 文档附加信息 |

Metadata 可以记录：

- 原始文件路径。
- 文件类型。
- 文档标题。
- 创建时间。
- 业务分类。

Metadata 可以帮助后续进行来源追踪和条件过滤。

## 5.4 Document Loader 文档加载器

Document Loader 负责读取外部文档并转换为统一的 Document 对象。

常见数据来源：

- TXT。
- Markdown。
- PDF。
- Word。
- HTML。
- 数据库记录。

项目中已经实现 TextFileDocumentLoader，通过 ClassLoader 读取 resources 下的 TXT 文件。

## 5.5 TextSplitter 文档切分

由于原始文档可能很长，通常不能直接将整个文档作为一个检索单元。

因此需要将文档切分为多个 Chunk。

Chunk 表示一个相对独立的文本片段。

常见切分策略：

- 固定字符长度切分。
- 按段落切分。
- 按句子切分。
- 按 Markdown 标题切分。
- 递归文本切分。

切分时需要考虑：

### Chunk Size

Chunk Size 表示每个 Chunk 的目标长度。

过小可能导致语义不完整，过大可能导致检索内容不够精准。

### Overlap

Overlap 表示相邻 Chunk 之间重复保留的文本长度。

例如：

```text
Chunk 1：Agent 可以理解用户需求并调用工具。
Chunk 2：并调用工具。工具执行完成后返回结果。
```

重复部分可以在一定程度上避免重要信息恰好被切分边界截断。

### 保留语义边界

相比单纯按固定字符长度切分，优先考虑段落和句子边界通常更有利于保持文本语义完整。

但这并不是绝对规则，具体还需要根据文档类型和检索效果调整。

## 5.6 Embedding 向量化

Embedding 是将文本转换为向量表示的技术。

Embedding Model 接收文本，输出一个固定维度的向量。

例如：

```text
"Agent 可以调用工具完成任务"
             |
             v
       Embedding Model
             |
             v
[0.12, 0.35, -0.21, 0.48, ...]
```

上面的数字仅用于说明向量形式，并不是真实模型输出。

Embedding 的主要用途是让计算机能够在向量空间中比较文本的语义关联。

需要区分三个概念：

- Embedding：向量嵌入技术。
- Embedding Model：负责文本向量化的模型。
- Embedding Vector：模型输出的向量。

### Embedding 与 LLM 的区别

| 对比 | Embedding Model | LLM |
|---|---|---|
| 输入 | 文本 | Prompt、消息和上下文 |
| 输出 | 数值向量 | 文本或结构化结果 |
| 主要用途 | 语义表示、相似度检索 | 理解、推理、生成 |
| RAG 中的职责 | 将文档和查询向量化 | 根据检索资料生成答案 |

在 RAG 中，知识库文档和用户查询通常需要使用相同或兼容的 Embedding 模型。

否则向量空间可能不兼容，无法进行有意义的相似度比较。

## 5.7 Vector Store 向量存储

Vector Store 用于保存 Chunk 对应的向量及其关联数据。

一条向量记录通常包含：

- Chunk ID。
- 原始文档 ID。
- Chunk 文本。
- Metadata。
- Embedding Vector。

常见向量数据库：

- Milvus。
- Pinecone。
- Weaviate。
- Qdrant。

学习阶段可以使用内存实现验证流程；生产环境通常需要考虑持久化、索引、并发访问和数据规模。

## 5.8 Retriever 相似度检索

Retriever 根据用户问题检索相关 Chunk。

基本过程：

1. 将用户问题转换为向量。
2. 从 Vector Store 获取候选向量。
3. 计算查询向量与候选向量的相似度。
4. 按相似度排序。
5. 返回 Top-K 结果。

### 余弦相似度

余弦相似度用于衡量两个向量方向的接近程度。

计算公式：

cos(A, B) = (A · B) / (||A|| × ||B||)

一般情况下：

- 越接近 1，方向越相似。
- 接近 0，方向越接近正交。
- 越接近 -1，方向越相反。

实际语义检索效果取决于 Embedding 模型、数据、训练目标和检索配置，不能仅凭公式保证语义准确性。

### Top-K

Top-K 表示从检索结果中选取相似度最高的 K 条记录。

例如 Top-K = 3，表示返回最相关的三个候选 Chunk。

K 值过小可能遗漏相关信息，过大则可能引入无关上下文。

## 5.9 Prompt Augmentation 上下文增强

检索完成后，需要将相关 Chunk 组织为模型能够理解的上下文。

例如：

```text
请根据以下参考资料回答用户问题。

参考资料 1：
Agent 是能够感知环境、调用工具并完成任务的智能系统。

参考资料 2：
Tool 是 Agent 调用外部能力的工具。

用户问题：
什么是 Agent？
```

LLM 根据检索资料和用户问题生成回答。

RAG 的核心不是简单地把搜索结果拼接到 Prompt 中，而是通过检索相关知识，尽可能为模型提供有用且可信的参考上下文。

---

# 第六章：Agent 与 RAG 的结合

## 6.1 Agent 和 RAG 的关系

Agent 与 RAG 不是同一个概念。

Agent 负责组织任务、进行决策和调用工具。

RAG 负责从外部知识库检索相关资料，为模型生成答案提供知识支持。

RAG 可以作为 Agent 的一种能力。

例如：

```text
用户问题
   |
   v
Agent
   |
   v
判断是否需要查询知识库
   |
   v
RAG Retriever
   |
   v
检索相关 Chunk
   |
   v
构建上下文
   |
   v
LLM
   |
   v
最终回答
```

也可以将 Retriever 封装成 Agent Tool，让模型根据任务需要主动调用知识库检索工具。

## 6.2 企业内部技术助手案例

假设企业内部有大量技术文档：

- Java 开发规范。
- 微服务架构文档。
- 数据库设计规范。
- 接口文档。
- 运维手册。
- 故障处理记录。

用户询问：

“服务调用失败时，我们项目的重试策略是什么？”

系统可以：

1. 接收用户问题。
2. 将问题转换为向量。
3. 检索重试机制相关文档。
4. 取回相关 Chunk。
5. 构建 RAG 上下文。
6. 将上下文交给 LLM。
7. 返回基于企业文档的回答。

这个案例能够体现 RAG 在企业知识管理中的实际价值。

---

# 第七章：Agent 与 RAG 的可靠性和工程实践

## 7.1 模型调用重试

模型调用属于远程网络请求，需要考虑网络异常、超时和服务端错误。

实践中应该：

- 限制最大重试次数。
- 区分可重试异常。
- 使用指数退避。
- 使用随机抖动。
- 避免重复执行整个 Agent 流程。

## 7.2 会话并发控制

同一个用户的同一个会话可能同时收到多个请求。

如果同时修改历史消息，可能出现消息顺序混乱。

可以采用会话级锁控制：

- 相同 userId 和 conversationId 的请求串行执行。
- 不同会话允许并行执行。

单 JVM 锁不能解决多 JVM 部署时的分布式并发问题。

## 7.3 工具执行超时

工具可能访问外部 HTTP 服务、数据库或其他系统。

如果工具长时间不返回，会影响 Agent 的整体执行。

因此需要根据业务为工具执行设置超时控制，并妥善处理超时后的执行结果和审计记录。

## 7.4 工具幂等性

如果工具涉及写操作，例如创建订单或支付，必须考虑重复执行问题。

可以通过业务幂等键、唯一请求 ID 或数据库唯一约束等方式降低重复操作风险。

## 7.5 审计与日志

企业 Agent 需要能够追踪：

- 用户请求。
- 使用的模型。
- 工具调用名称。
- 工具执行结果。
- 执行耗时。
- 异常信息。

日志和审计记录应避免直接保存 API Key、密码等敏感信息。

## 7.6 RAG 检索质量

RAG 的最终效果不仅取决于 LLM，也取决于知识库质量和检索质量。

常见优化方向：

1. 优化文档解析。
2. 优化 Chunk 切分。
3. 使用合适的 Embedding 模型。
4. 优化 Top-K。
5. 增加 Metadata 过滤。
6. 引入混合检索。
7. 使用 Reranker 重排序。
8. 控制最终上下文长度。
9. 建立检索效果评估集。

---

# 第八章：RAG 与 Agent 常见面试问题

## 8.1 什么是 Agent？

Agent 是能够理解用户目标、进行任务决策，并通过调用工具完成任务的智能系统。它通常由 LLM、Tool、Memory 和 Agent Loop 等部分组成。

## 8.2 什么是 RAG？

RAG 是检索增强生成。它先从外部知识库检索与用户问题相关的资料，再将资料作为上下文提供给 LLM，帮助模型生成更符合外部知识的回答。

## 8.3 Embedding 是什么？

Embedding 是一种向量嵌入技术，通过训练好的模型将文本转换为固定维度的稠密向量，使计算机能够在向量空间中比较文本之间的语义关联。

## 8.4 Embedding 和 LLM 有什么区别？

Embedding 模型主要负责将文本转换为向量，用于语义表示和检索；LLM 主要负责理解输入、推理和生成文本。在 RAG 中，Embedding 负责检索阶段的向量化，LLM 负责根据检索结果生成最终答案。

## 8.5 RAG 的完整流程是什么？

知识库构建阶段：

Document Loader 加载文档，TextSplitter 将文档切分为 Chunk，Embedding Model 将 Chunk 转换为向量，最后存入 Vector Store。

查询阶段：

用户问题经过 Embedding Model 转换为向量，Retriever 根据相似度检索 Top-K Chunk，将结果组织为上下文交给 LLM，最终生成答案。

## 8.6 Agent 和 RAG 有什么区别？

Agent 是任务执行与决策系统，RAG 是知识检索增强技术。

Agent 可以调用 RAG 获取外部知识，RAG 也可以作为普通 LLM 应用的一部分独立使用。

## 8.7 Function Calling 是什么？

Function Calling 是模型生成结构化工具调用请求的机制。模型负责决定调用哪个工具以及提供什么参数，真正的工具执行由 Java 应用完成。

## 8.8 为什么需要 ChatMemory？

因为模型调用通常不会自动保存业务系统中的完整对话历史。ChatMemory 可以保存多轮交互记录，使系统在后续请求中继续提供必要的历史上下文。

## 8.9 为什么需要 SummaryMemory？

随着对话不断增长，原始消息可能超过模型上下文窗口。SummaryMemory 将较早的历史内容压缩为摘要，降低上下文占用，同时保留重要信息。

## 8.10 为什么 RAG 需要 Chunk？

文档可能很长，直接使用整篇文档进行检索不够灵活。切分成 Chunk 后，可以根据用户问题检索更细粒度的知识片段，提高知识定位能力。

---

# 第九章：项目实现情况与后续规划

## 9.1 当前项目已实现内容

### Agent 基础能力

- ModelClient 统一接口。
- 多模型客户端实现。
- Function Calling。
- ToolExecutor。
- Agent Loop。
- ChatMemory。
- SummaryMemory。
- AgentContext。

### Agent 工程能力

- 模型调用异常处理。
- 有限次数重试。
- 指数退避与 Full Jitter。
- 会话级并发控制。
- 工具执行超时。
- 工具执行审计。
- 基础幂等控制。

### RAG 基础能力

- Document 文档对象。
- TextFileDocumentLoader。
- Chunk 文本片段。
- TextSplitter 文档切分。
- EmbeddingModelService 向量化接口。
- SimpleEmbeddingModel 模拟向量化。
- VectorStoreService 向量存储接口。
- 内存向量存储实现。
- RetrieverService 相似度检索。
- 余弦相似度计算。
- Top-K 检索。
- RAG 上下文构建。
- Agent 与 RAG 的基础集成。

## 9.2 当前尚待完成的能力

当前模拟 Embedding 使用文本哈希生成伪随机向量，主要用于验证数据流，不具备真实语义检索能力。

后续计划：

1. 接入阿里云百炼 Qwen Embedding。
2. 使用真实向量验证语义检索效果。
3. 接入 Milvus 向量数据库。
4. 完善 RAG 检索质量评估。
5. 学习 Metadata 过滤、混合检索和重排序。
6. 学习 Spring AI，逐步了解成熟框架的抽象和工程实现。

## 9.3 项目最终目标

通过本项目掌握 Java AI Agent 的完整技术链路：

```text
Java AI Agent
      |
      +-- LLM 模型调用
      |
      +-- Function Calling
      |
      +-- Tool 工具执行
      |
      +-- Memory 记忆管理
      |
      +-- Agent Loop
      |
      +-- RAG 知识检索
      |      |
      |      +-- Document Loader
      |      +-- Text Splitter
      |      +-- Embedding
      |      +-- Vector Store
      |      +-- Retriever
      |
      +-- 工程可靠性
             |
             +-- 重试
             +-- 并发控制
             +-- 超时控制
             +-- 审计
```

最终希望能够独立设计并实现一个具备模型调用、工具执行、多轮记忆和知识检索能力的 Java AI Agent 系统。

---

# 附录：术语速查

| 术语 | 含义 |
|---|---|
| LLM | 大语言模型 |
| Agent | 智能体 |
| Tool | 外部工具 |
| Function Calling | 结构化工具调用机制 |
| Agent Loop | Agent 执行循环 |
| Memory | 记忆管理 |
| ChatMemory | 原始对话记忆 |
| SummaryMemory | 对话摘要记忆 |
| RAG | 检索增强生成 |
| Document | 原始文档 |
| Chunk | 文档切分片段 |
| Embedding | 向量嵌入 |
| Embedding Model | 向量化模型 |
| Vector | 向量 |
| Vector Store | 向量存储 |
| Retriever | 检索器 |
| Top-K | 返回相似度最高的 K 条结果 |
| Cosine Similarity | 余弦相似度 |
| Metadata | 元数据 |
| Reranker | 重排序模型 |
| Hybrid Search | 混合检索 |

---

**文档说明：** 本手册同时覆盖基础原理和工程实践。项目实现状态以第九章为准，尚未实现的能力属于后续学习规划，不代表当前系统已经具备生产环境部署能力。
