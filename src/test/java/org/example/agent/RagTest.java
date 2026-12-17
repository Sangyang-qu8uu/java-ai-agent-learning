
package org.example.agent;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.example.agent.core.Agent;
import org.example.agent.rag.api.EmbeddingModelService;
import org.example.agent.rag.api.RetrieverService;
import org.example.agent.rag.api.VectorStoreService;
import org.example.agent.rag.chunk.Chunk;
import org.example.agent.rag.document.Document;
import org.example.agent.rag.loader.TextFileDocumentLoader;
import org.example.agent.rag.retrieval.RetrievalRequest;
import org.example.agent.rag.retrieval.RetrievalResult;
import org.example.agent.rag.splitter.TextSplitter;
import org.example.agent.rag.vectorstore.VectorRecord;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.util.StopWatch;

import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description RAG 知识库构建流程集成测试
 * @since 2026/12/15
 */
@Slf4j
@SpringBootTest
public class RagTest {

    @Resource
    private VectorStoreService vectorStoreService;

    @Resource
    private RetrieverService retrieverService;

    /** Embedding 文本向量化查询 */
    @Resource(name = "qwenEmbeddingModelServiceImpl")
    private EmbeddingModelService embeddingModelService;

    @Resource
    private Agent agent;

    @Resource(name = "embeddingExecutor")
    private ExecutorService embeddingExecutor;

    @Test
    public void testRagKnowledgeBaseBuild() {

        // 创建计时器，用于统计 RAG 各个步骤的耗时
        StopWatch stopWatch = new StopWatch("RAG 全流程耗时");

        log.info("========== 1. 开始加载文档 ==========");

        stopWatch.start("文档加载");

        Document document = TextFileDocumentLoader.load(
                "rag/java-ai-agent-technical-manual.md"
        );

        stopWatch.stop();

        log.info("========== 2. 文档加载完成 ==========");

        // 暂时将 Chunk Size 从 40 调整为 300
        TextSplitter textSplitter = new TextSplitter(300, 0);

        log.info("========== 3. 开始切分文档 ==========");

        stopWatch.start("文档切分");

        List<Chunk> chunkList = textSplitter.split(document);

        stopWatch.stop();

        log.info("========== 4. 文档切分完成，Chunk 数量：{} ==========",
                chunkList.size());

        // 提取所有 Chunk 的文本
        stopWatch.start("Chunk 文本提取");

        List<String> texts = chunkList.stream()
                .map(Chunk::getContent)
                .toList();

        stopWatch.stop();

        // 批量向量化，由 Embedding 服务内部负责拆分批次和并发执行
        log.info("========== 5. 开始批量 Embedding ==========");

        stopWatch.start("批量 Embedding");

        List<float[]> vectors = embeddingModelService.embed(texts);

        stopWatch.stop();

        log.info("Embedding 完成，向量数量：{}", vectors.size());

        // 将向量与 Chunk 对应并保存
        stopWatch.start("向量存储");

        for (int i = 0; i < chunkList.size(); i++) {

            Chunk chunk = chunkList.get(i);

            float[] vector = vectors.get(i);

            VectorRecord record = new VectorRecord(chunk, vector);

            vectorStoreService.add(record);
        }

        stopWatch.stop();

        log.info("========== 5. 向量存储完成 ==========");

        stopWatch.start("获取向量记录");

        List<VectorRecord> vectorRecordList = vectorStoreService.getAll();

        stopWatch.stop();

        log.info("向量记录总数：{}", vectorRecordList.size());

        // ==================== RAG 检索阶段 ====================

        log.info("========== 6. 开始 RAG 检索 ==========");

        // 模拟用户提问
        String query = "1+1？";

        RetrievalRequest request = new RetrievalRequest();
        request.setQuery(query);

        // 根据用户问题检索相关 Chunk
        stopWatch.start("Retriever 检索");

        List<RetrievalResult> results = retrieverService.retrieve(request);

        stopWatch.stop();

        log.info("检索完成，命中 Chunk 数量：{}", results.size());

        // 输出检索结果
        for (int i = 0; i < results.size(); i++) {
            RetrievalResult result = results.get(i);

            log.info("检索排名：{}", i + 1);
            log.info("相似度分数：{}", result.getScore());
            log.info("检索内容：{}", result.getChunk().getContent());
        }

        // ==================== RAG 上下文构建阶段 ====================

        log.info("========== 7. 开始构建 RAG 上下文 ==========");

        stopWatch.start("RAG 上下文构建");

        String context = retrieverService.buildContext(results);

        stopWatch.stop();

        log.info("RAG 上下文构建完成：\n{}", context);

        // ==================== Agent + RAG 阶段 ====================

        log.info("========== 8. 开始 Agent + RAG 对话 ==========");

        // 将用户问题交给 Agent，由 Agent 内部执行 RAG 检索和回答
        stopWatch.start("Agent + RAG 执行");

        String answer = agent.runWithRag(query);

        stopWatch.stop();

        log.info("Agent 最终回答：\n{}", answer);

        log.info("========== RAG 全流程测试完成 ==========");

        // 打印所有步骤的耗时统计
        log.info("\n{}", stopWatch.prettyPrint());

        // 打印总耗时
        log.info("RAG 全流程总耗时：{} ms",
                stopWatch.getTotalTimeMillis());
    }
}
