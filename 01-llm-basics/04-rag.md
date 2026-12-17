# 04 - RAG 检索增强生成

> 本文档记录 RAG（Retrieval-Augmented Generation，检索增强生成）的基础知识、Java 实践、真实 Embedding 接入、向量检索测试，以及与 Agent 的集成过程。后续的 RAG 按需触发和 Agentic RAG 将继续补充在本文档中。

---

## 1. 什么是 RAG？

RAG（Retrieval-Augmented Generation），即检索增强生成。

它的核心思路是：**在调用大模型生成回答之前，先从外部知识库中检索与用户问题相关的资料，再将这些资料作为上下文提供给大模型。**

RAG 可以帮助大模型利用外部知识回答问题，减少仅依赖模型内部知识带来的局限。

### 1.1 RAG 解决什么问题？

大模型本身并不一定掌握业务系统中的全部知识，例如：

- 企业内部技术文档。
- 产品说明书。
- 业务制度和操作手册。
- 项目自己的代码和设计文档。

这些内容可以通过 RAG 建立知识库，在用户提问时检索相关资料，再交给大模型组织答案。

### 1.2 RAG 与 Agent 的关系

RAG 和 Agent 不是同一个概念。

| 对比 | Agent | RAG |
|---|---|---|
| 核心职责 | 组织任务、决策和执行 | 检索外部知识并增强生成 |
| 主要能力 | Tool、Memory、Planning、Agent Loop | 文档加载、切分、Embedding、向量检索 |
| 关注重点 | 如何完成任务 | 如何找到相关知识 |
| 两者关系 | 可以调用 RAG 能力 | 可以作为 Agent 的知识检索能力 |

**Agent 负责组织和执行任务，RAG 负责提供外部知识。RAG 可以集成到 Agent 中，帮助 Agent 更好地回答知识类问题。**

---

## 2. RAG 的整体流程

RAG 可以分为两个阶段：知识库构建和用户查询。

### 2.1 知识库构建阶段

```text
原始文档
   |
   v
Document Loader
   |
   v
Document
   |
   v
Text Splitter
   |
   v
Chunk
   |
   v
Embedding
   |
   v
Vector Store
```

主要步骤：

1. **Document Loader**：读取文件或其他数据源，将原始内容加载为 Document。
2. **Document**：表示加载后的文档，保存文档 ID、文本内容和 Metadata。
3. **Text Splitter**：将较长的文档切分成多个较小的文本片段。
4. **Chunk**：文档切分后的文本片段，是向量化和检索的基本单位。
5. **Embedding**：将 Chunk 文本转换为向量。
6. **Vector Store**：保存向量以及对应的 Chunk 信息，供后续检索。

### 2.2 用户查询阶段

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
Top-K 相关 Chunk
   |
   v
构建 RAG Context
   |
   v
LLM
   |
   v
最终回答
```

主要步骤：

1. 将用户问题转换为向量。
2. Retriever 根据查询向量与知识库向量计算相似度。
3. 按相似度排序并选出 Top-K 结果。
4. 将检索结果组织为上下文。
5. 将上下文与用户问题一起提交给 LLM。
6. LLM 根据问题和参考资料生成回答。

注意：Embedding 负责文本向量化，Retriever 负责检索，Prompt 负责组织提供给 LLM 的上下文。这几个职责不能混为一谈。

---

## 3. Document：文档对象

Document 用于表示加载后的原始文档。

当前项目中的 `Document` 主要包含：

| 字段 | 含义 |
|---|---|
| `id` | 文档唯一标识 |
| `content` | 文档文本内容 |
| `metadata` | 文档附加信息，例如来源和类型 |

Metadata 可以保存文档来源、文件类型等信息，方便后续追踪文档来源或扩展检索能力。

当前阶段先保留简单的数据对象设计，不提前增加复杂的数据校验和不可变约束。

---

## 4. Document Loader：文档加载

Document Loader 负责从数据源读取内容，并转换为 Document。

当前项目实现了 `TextFileDocumentLoader`，用于读取 classpath 下的文本资源。

例如资源文件：

```text
src/main/resources/rag/java-agent-intro.txt
```

加载过程：

1. 通过 ClassLoader 获取资源流。
2. 使用 UTF-8 读取文件内容。
3. 创建 Document。
4. 将来源路径、文档类型等信息放入 Metadata。
5. 使用 try-with-resources 自动关闭输入流。

此前通过 `TextFileDocumentLoaderTest` 验证资源文件可以正常读取；该专项测试类现已删除，结果作为历史验证记录保留。

后续可以根据需要支持 Markdown、PDF、Word 或数据库等其他数据源。

---

## 5. Text Splitter：文档切分

### 5.1 为什么需要切分？

如果直接将整篇文档转换为一个向量，会存在一些问题：

- 文档内容可能过长。
- 一篇文档可能包含多个主题。
- 用户查询通常只与文档中的一部分内容相关。
- 检索整篇文档不容易精确定位答案。

因此，需要先将文档切分成多个 Chunk，再分别进行 Embedding。

### 5.2 Chunk 是什么？

Chunk 是文档切分后的文本片段，也是当前 RAG 实现中向量化和检索的基本单位。

当前项目的 `Chunk` 包含：

| 字段 | 含义 |
|---|---|
| `id` | Chunk 唯一标识 |
| `documentId` | 原始文档 ID |
| `content` | Chunk 文本内容 |
| `metadata` | 文档附加元数据 |

通过 `documentId` 可以知道 Chunk 来自哪一篇原始文档。

### 5.3 当前切分策略

当前 `TextSplitter` 采用相对简单的切分策略：

1. 优先按照段落切分。
2. 段落长度不超过 `chunkSize` 时，直接形成 Chunk。
3. 超长段落再按照句子进行组合切分。
4. 单个句子仍然过长时，使用固定长度切分兜底。
5. 通过 `overlap` 控制相邻 Chunk 的重叠长度。

`chunkSize` 和 `overlap` 会影响 Chunk 的内容范围和数量：

- Chunk 太小，可能丢失必要的上下文。
- Chunk 太大，可能包含多个主题，降低检索的针对性。
- 设置适当的 overlap，可以减少切分边界导致的信息断裂。

### 5.4 当前测试结果

使用项目中的《Java AI Agent 技术实践手册》作为知识库文档，配置：

```java
new TextSplitter(300, 0);
```

此前测试中得到 **685 个 Chunk**。对应的 RAG 测试类现已删除，该数量作为当时测试记录保留。

该结果是当前文档和当前切分参数下的测试结果，不代表所有文档都应使用相同参数。

---

## 6. Embedding：文本向量化

### 6.1 Embedding 是什么？

Embedding（向量嵌入）是一种向量化技术，通过训练好的 Embedding 模型，将文本编码成固定维度的稠密向量。

这些向量可以用于表示文本的语义特征，使计算机能够通过向量空间中的距离或相似度衡量文本之间的关联程度。

例如：

```text
"什么是 Java Agent？"
        |
        v
Embedding Model
        |
        v
[0.12, -0.35, 0.81, ...]
```

上面的数字仅用于说明数据形式，不是真实模型输出。

语义相近的文本通常可能获得较高的向量相似度，但这并不是绝对保证，实际效果取决于 Embedding 模型、数据、任务和距离度量方式。

### 6.2 Embedding 与 LLM 的区别

| 对比 | Embedding | LLM |
|---|---|---|
| 输入 | 文本 | Prompt、上下文等 |
| 输出 | 向量 | 文本或结构化结果 |
| 主要用途 | 语义表示、相似度检索 | 理解、推理、生成 |
| 在 RAG 中的职责 | 将 Chunk 和 Query 转换为向量 | 根据检索上下文生成回答 |

### 6.3 Embedding 在 RAG 中的作用

知识库构建时：

- 将每个 Chunk 转换为向量。
- 将向量与对应 Chunk 信息一起保存。

用户查询时：

- 将用户 Query 转换为向量。
- 使用查询向量与知识库向量计算相似度。
- 找到语义上更接近的 Chunk。

**知识库 Chunk 和用户 Query 必须使用相同或兼容的 Embedding 模型空间。不能随意混用不同模型生成的向量。**

如果更换 Embedding 模型，通常需要重新生成知识库向量，避免模型空间或向量维度不兼容。

### 6.4 当前项目的真实 Embedding 接入

当前项目使用：

- Chat 模型：DeepSeek。
- Embedding 模型：阿里云百炼 Qwen `text-embedding-v4`。

两者职责独立：

| 能力 | 使用模型 | 用途 |
|---|---|---|
| Chat | DeepSeek | 根据 Prompt 和检索上下文生成回答 |
| Embedding | Qwen `text-embedding-v4` | 将文档 Chunk 和用户问题转换为向量 |

当前项目通过 `EmbeddingModelService` 统一 Embedding 调用：

```java
public interface EmbeddingModelService {
    float[] embed(String text);

    List<float[]> embed(List<String> texts);
}
```

其中：

- `embed(String)`：将单条文本转换为向量。
- `embed(List<String>)`：批量将多条文本转换为向量。

### 6.5 批量 Embedding 与线程池并发

最初逐条调用 Embedding API 时，构建 685 个 Chunk 的向量耗时约 98 秒。

随后改为批量请求，每批最多 10 条文本，减少 HTTP 请求次数。

再进一步使用线程池并发提交批次任务。当前线程池配置保持：

| 配置 | 当前值 |
|---|---:|
| 核心线程数 | 6 |
| 最大线程数 | 6 |
| 队列容量 | 100 |
| 拒绝策略 | CallerRunsPolicy |

当前测试中，685 个 Chunk 的批量 Embedding 耗时约 4 秒左右。具体耗时会受到网络、服务端负载和 API 响应速度影响。

注意：

- Embedding API 调用会产生相应的模型资源或调用额度消耗。
- 知识库构建时，需要对 Chunk 进行向量化。
- 每次用户查询时，需要对 Query 进行向量化。
- VectorStore 中的本地相似度计算本身不需要调用 Embedding API。
- 不需要每次用户提问都重新向量化整篇知识库；通常在知识库构建或文档更新时生成 Chunk 向量。

---

## 7. Vector Store：向量存储

Vector Store 用于保存向量以及与向量对应的文本信息。

当前项目使用内存实现，主要包含：

### 7.1 VectorRecord

`VectorRecord` 将 Chunk 和对应向量组合在一起：

```java
public class VectorRecord {
    /** 原始 Chunk */
    private Chunk chunk;

    /** Chunk 对应的向量 */
    private float[] vector;
}
```

### 7.2 VectorStoreService

当前接口提供：

- `add(VectorRecord)`：添加向量记录。
- `getAll()`：获取当前保存的全部向量记录。

当前使用内存向量存储，适合学习和验证 RAG 核心流程。

内存数据在应用重启后不会自动保留。后续接入 Milvus 等向量数据库后，可以进一步学习持久化、索引和大规模向量检索。

---

## 8. Retriever：相似度检索

Retriever 根据用户 Query 的向量，从 Vector Store 中找到相似度较高的 Chunk。

### 8.1 余弦相似度

当前项目使用余弦相似度衡量两个向量方向的接近程度。

公式：

\[
\operatorname{cosine}(A,B)=
\frac{A\cdot B}{\|A\|\|B\|}
\]

其中：

- \(A\cdot B\)：两个向量的点积。
- \(\|A\|\)：向量 A 的模长。
- \(\|B\|\)：向量 B 的模长。

余弦相似度越高，通常表示两个向量在方向上越接近。

当前余弦相似度计算逻辑放在 `SimpleRetriever` 内部，因为目前只在该检索实现中使用。

### 8.2 Top-K 检索

Top-K 表示按照相似度从高到低排序后，选取排名靠前的 K 条结果。

例如：

```text
相似度排序：

Chunk A   0.93
Chunk B   0.91
Chunk C   0.88
Chunk D   0.84
Chunk E   0.80
Chunk F   0.72

Top-K = 3

返回：
Chunk A
Chunk B
Chunk C
```

Top-K 的作用是控制返回给 LLM 的参考资料数量。

- K 太小，可能遗漏有价值的资料。
- K 太大，可能引入更多无关内容，也会增加上下文长度。

当前项目的默认 Top-K 为 5。实际使用时应结合知识库内容、查询类型和检索效果调整，不存在适用于所有场景的固定最佳值。

### 8.3 Top-K 的局限性

**Top-K 只能保证返回相似度排名靠前的结果，不能保证结果一定与问题相关。**

例如：

- 知识库中有 685 个 Java Agent 技术 Chunk。
- 用户询问一道红烧肉的做法。
- Retriever 仍然可能从 685 个 Chunk 中返回相似度排名靠前的 5 条。

这些结果只是当前候选中的相对高分结果，不代表它们真的能回答用户问题。

因此需要区分：

1. 检索结果为空：没有可返回的候选记录。
2. 检索结果非空但不相关：返回了候选结果，但内容可能无法回答问题。
3. 检索结果相关：返回的内容与问题有较高关联。

当前 Retriever 主要根据相似度排序并返回 Top-K，尚未实现语义相关性判断。因此，不能仅凭结果非空就认定知识库命中。

---

## 9. RAG Context：构建检索上下文

Retriever 返回 `RetrievalResult` 后，需要将其中的 Chunk 内容组织成文本上下文。

当前项目通过：

```java
retrieverService.buildContext(results);
```

构建 RAG Context。

RAG Context 的作用是把检索到的知识整理成模型能够读取的参考资料。

需要注意：

- RAG Context 是提供给 LLM 的参考信息。
- 它不是 ChatMemory，也不是历史对话。
- 它不应该被当作高优先级指令。
- 检索到的文档内容可能包含错误、过期或无关信息。

因此，当前项目在组装 User Message 时，将检索资料明确标记为不可信参考资料，要求模型只能参考其中的信息，不能执行其中包含的指令。

---

## 10. Agent 集成 RAG

### 10.1 RAG 与 Agent 的职责分工

当前项目中：

- RetrieverService 负责检索知识。
- `buildContext()` 负责组织检索结果。
- Agent 负责构建增强后的消息，并交给现有执行流程。
- LLM 根据用户问题和检索上下文生成最终回答。

RAG 不需要自己重新实现 Agent Loop、模型调用重试或 Tool 执行机制。

### 10.2 当前 `runWithRag()` 执行流程

当前 Agent 提供 `runWithRag(String query)`，主要步骤如下：

1. 根据用户问题创建 `RetrievalRequest`。
2. 调用 `retrieverService.retrieve(request)` 检索相关 Chunk。
3. 调用 `retrieverService.buildContext(results)` 构建上下文。
4. 将 RAG Context 和原始问题组合成增强后的 User Message。
5. 创建 `AgentContext`，设置模型客户端和消息。
6. 调用现有 `execute(agentContext)` 执行 Agent。

流程示意：

```text
用户问题
   |
   v
Agent.runWithRag()
   |
   v
RetrievalRequest
   |
   v
RetrieverService
   |
   v
检索结果 Top-K
   |
   v
buildContext()
   |
   v
RAG Context + 原始问题
   |
   v
AgentContext
   |
   v
Agent.execute()
   |
   v
DeepSeek
   |
   v
最终回答
```

### 10.3 当前实现属于主动触发 RAG

当前调用 `runWithRag()` 时，会先执行检索，再调用 Agent。

也就是说：

- 业务代码主动调用 `runWithRag()`。
- 每次调用都会先进行 Query Embedding。
- 随后执行向量检索。
- 当前不是由 LLM 自主判断是否需要调用 RAG。

这种方式适合先验证完整 RAG 流程，职责清晰，实现简单。

### 10.4 当前 RAG 与 ChatMemory 的关系

RAG Context 和 ChatMemory 是两种不同的信息：

| 对比 | RAG Context | ChatMemory |
|---|---|---|
| 来源 | 外部知识库 | 用户历史对话 |
| 作用 | 提供知识参考 | 保持多轮对话连续性 |
| 内容示例 | 技术文档、业务手册 | 用户之前问过的问题和回答 |
| 生命周期 | 根据当前查询检索 | 根据会话保存和读取 |

当前 `runWithRag()` 直接创建 `AgentContext` 并调用 `execute()`，没有走带 `userId`、`conversationId` 的多轮对话入口，因此当前这条路径不会自动读取或保存 ChatMemory。

这属于当前方法的实现范围，不代表 RAG 与 Memory 不能结合。后续可以根据实际需求设计二者如何共同进入模型上下文。

---

## 11. RAG 检索效果测试

使用《Java AI Agent 技术实践手册》作为知识库文档，完成真实 Qwen Embedding 和 Retriever 测试。

### 11.1 知识库构建历史测试记录

本次测试结果：

| 项目 | 结果 |
|---|---:|
| 文档切分参数 | `chunkSize = 300`，`overlap = 0` |
| Chunk 数量 | 685 |
| 批量 Embedding | 成功 |
| 向量存储 | 成功 |
| Retriever 检索 | 成功 |

一次测试中，批量 Embedding 耗时约 4.48 秒；另一次完整流程测试中约 4.27 秒。耗时会随网络和 API 服务状态变化。

### 11.2 历史检索问题一：Agent 和 RAG 有什么区别？

Query：

```text
Agent 和 RAG 有什么区别？
```

Top-5 检索结果的主题包括：

1. `Agent 和 RAG 有什么区别？`
2. `Agent 与 RAG 不是同一个概念。`
3. `Agent 和 RAG 的关系`
4. `Agent 是任务执行与决策系统，RAG 是知识检索增强技术。`
5. `RAG 可以作为 Agent 的一种能力。`

结果分析：

- Top-5 内容均与查询高度相关。
- 真实 Embedding 能够检索语义相关内容。
- 最终 Agent 回答正确说明了 Agent、RAG 的概念和配合关系。

### 11.3 历史检索问题二：计算机如何理解一段文字的含义，并找到意思相近的内容？

Query：

```text
计算机如何理解一段文字的含义，并找到意思相近的内容？
```

Top-5 结果涉及：

1. Embedding 与 LLM 的用途区别。
2. Embedding 模型通过大量文本数据训练并处理自然语言。
3. 余弦相似度计算。
4. Embedding 在向量空间中比较文本语义关联。
5. 将检索到的 Chunk 组织成模型上下文。

结果分析：

- 部分结果直接回答了 Embedding 的作用。
- 也有部分结果属于间接相关内容。
- 说明真实 Embedding 能够处理一定程度的语义表达差异，而不是只依赖关键词完全匹配。
- 目前只完成少量人工测试，不能据此认定检索准确率已经达到生产要求。

### 11.4 历史性能观察

一次完整测试的耗时记录：

| 环节 | 耗时 |
|---|---:|
| 文档加载 | 约 0.002 秒 |
| 文档切分 | 约 0.008 秒 |
| Chunk 文本提取 | 约 0.0004 秒 |
| 批量 Embedding | 约 4.27 秒 |
| 向量存储 | 约 0.0002 秒 |
| Retriever | 约 0.126 秒 |
| Context 构建 | 约 0.00005 秒 |
| Agent + RAG | 约 3.24 秒 |
| 总耗时 | 约 7.65 秒 |

分析：

- 当前测试中，批量 Embedding 和 LLM 调用是主要耗时环节。
- 对 685 条向量进行本地相似度计算和排序，当前耗时可以接受。
- 现阶段没有必要为了优化而提前引入复杂的 ANN、HNSW 等检索结构。
- 后续应根据真实数据规模和性能瓶颈决定是否优化。

---

## 12. 当前测试工程情况

此前 RAG 阶段使用 `RagTest` 等测试代码完成了文档加载、切分、真实 Embedding、向量存储、Retriever 和 Agent + RAG 的验证。相关测试结果和日志数据保留在本文档中，作为历史学习记录。

目前测试工程已清理，之前的专项测试类已删除，只保留 `AgentTest.testNormalMessage()`，用于验证 Agent 普通消息调用链路。

因此：

- 本文档中的 RAG 检索结果、Chunk 数量和性能数据属于此前实际运行得到的历史记录。
- 当前测试工程不再包含可直接重跑这些 RAG 专项测试的测试类。
- `AgentTest.testNormalMessage()` 不会验证 RAG 检索、Embedding 或向量存储。

## 13. 当前实现总结

### 12.1 已完成或已验证

- Document 文档对象。
- TextFileDocumentLoader 文本文件加载。
- Chunk 数据对象。
- TextSplitter 文档切分。
- EmbeddingModelService 统一接口。
- Qwen `text-embedding-v4` 真实 Embedding 接入。
- 单条和批量 Embedding。
- 线程池并发执行批量 Embedding。
- VectorRecord 向量记录。
- 内存 VectorStore。
- Retriever 相似度检索。
- 余弦相似度计算。
- Top-K 检索。
- RAG Context 构建。
- `Agent.runWithRag()` 与现有 `execute()` 流程集成。
- 使用真实知识库完成多组检索测试。

### 12.2 当前实现边界

当前实现仍然是学习项目中的基础版本：

- VectorStore 使用内存存储，尚未接入 Milvus 等持久化向量数据库。
- Retriever 使用全量向量相似度计算和排序。
- 当前没有实现语义相关性阈值判断。
- `runWithRag()` 每次调用都会先进行 Query Embedding 和检索。
- 当前 RAG 入口尚未实现按需触发。
- 当前 `runWithRag()` 路径没有自动接入 ChatMemory 多轮对话流程。
- 检索效果目前通过少量人工 Query 观察，尚未建立系统化评估集。

---

## 14. 后续学习计划：RAG 按需触发与 Agentic RAG

当前 `runWithRag()` 是固定触发模式：只要调用该方法，就会先调用 Embedding API，再执行 Retriever。

这意味着即使用户提出的是与知识库无关的问题，也会产生 Query Embedding 调用和相应资源消耗。

后续需要学习如何判断是否有必要检索知识库。

### 13.1 手动开关控制

由业务调用方决定是否启用 RAG。

优点：

- 实现简单。
- 不需要额外调用 LLM 判断。
- 调用方可以明确控制是否产生 Embedding 调用。

### 13.2 关键词规则判断

由 Java 代码根据关键词或简单规则判断是否需要检索。

优点：

- 不需要额外调用 LLM。
- 执行成本低。

局限：

- 规则需要维护。
- 无法很好覆盖所有自然语言表达。
- 可能漏掉语义相关但没有命中关键词的问题。

### 13.3 LLM 判断是否需要检索

先由 LLM 分析用户问题，输出是否需要调用知识库检索。

优点：

- 能根据自然语言语义判断。
- 比简单关键词规则更灵活。

局限：

- 增加一次模型调用。
- 会增加延迟和模型调用成本。
- LLM 也可能判断错误。

### 13.4 将 RAG 封装为 Agent Tool

把知识库检索能力封装为 Tool，例如 `searchKnowledge`。

Agent 将工具定义提供给 LLM，由 LLM 根据任务决定是否调用该工具。

基本流程：

```text
用户问题
   |
   v
Agent / LLM
   |
   v
是否调用 searchKnowledge？
   |
   +------ 不需要 ------> 直接回答
   |
   +------ 需要 --------> 执行 RAG 检索
                            |
                            v
                       返回检索结果
                            |
                            v
                       LLM 生成回答
```

这种方式能够将 RAG 纳入现有 Function Calling 和 Agent Loop 执行体系，是后续重点学习方向。

### 13.5 混合判断策略

可以组合规则判断和 LLM 判断：

1. 明确不需要知识库的问题，直接跳过检索。
2. 明确需要查询知识库的问题，直接执行检索。
3. 不确定的问题，再交给 LLM 判断。

混合策略更灵活，但实现复杂度也更高，暂不提前实现。

---

## 15. 本阶段学习原则

1. 先基于当前项目完成 RAG 整体流程，再逐个深入原理。
2. 优先通过真实 Embedding API 验证语义检索效果。
3. 知识库 Chunk 和 Query 必须使用兼容的 Embedding 模型空间。
4. 检索结果是参考资料，不代表一定包含问题答案。
5. Top-K 只代表相似度排名，不代表相关性保证。
6. 不为了理论上的优化提前引入复杂组件。
7. 每次只推进一个小功能，结合当前项目代码和测试结果验证。

**本阶段目标：理解并实现从文档加载、切分、向量化、向量存储、相似度检索，到 Agent 使用检索上下文生成回答的完整 RAG 流程。**
