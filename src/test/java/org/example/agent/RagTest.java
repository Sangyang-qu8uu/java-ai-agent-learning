
package org.example.agent;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.example.agent.api.EmbeddingModelService;
import org.example.agent.api.RagDocumentService;
import org.example.agent.api.RetrieverService;
import org.example.agent.api.VectorStoreService;
import org.example.agent.core.Agent;
import org.example.agent.rag.retrieval.RetrievalRequest;
import org.example.agent.rag.retrieval.RetrievalResult;
import org.example.agent.rag.vectorstore.VectorRecord;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.StopWatch;

import java.io.InputStream;
import java.util.Arrays;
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

    @Resource
    RagDocumentService ragDocumentService;

    @Resource
    private JdbcTemplate jdbcTemplate;

    @Test
    public void testRagKnowledgeBaseBuild() throws Exception {

        // 创建计时器，用于统计 RAG 各个步骤的耗时
        StopWatch stopWatch = new StopWatch("RAG 全流程耗时");

        log.info("========== 1. 开始加载文档 ==========");

        stopWatch.start("文档加载");

        // 从 classpath 读取测试文档
        ClassPathResource resource = new ClassPathResource(
                "rag/java-ai-agent-technical-manual.md"
        );

        byte[] fileBytes;

        try (InputStream inputStream = resource.getInputStream()) {
            fileBytes = inputStream.readAllBytes();
        }

        stopWatch.stop();

        log.info("========== 2. 文档加载完成，文件大小：{} 字节 ==========",
                fileBytes.length);

        // 模拟前端上传文件
        // 当前 RagDocumentServiceImpl 只允许 TXT 文件，
        // 因此这里将文件名设置为 .txt，内容仍然是原 Markdown 文本。
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "java-ai-agent-technical-manual.txt",
                "text/plain",
                fileBytes
        );

        log.info("========== 3. 开始构建 RAG 知识库 ==========");

        stopWatch.start("RAG 知识库构建");

        // 调用统一的文档入库入口
        // 内部完成：
        // 1. 保存 rag_document
        // 2. 保存 rag_document_version
        // 3. 加载文档内容
        // 4. TextSplitter 文本切分
        // 5. 保存 rag_chunk，MySQL 自动生成 Chunk ID
        // 6. 查询数据库中的 Chunk ID
        // 7. 批量 Embedding
        // 8. 保存 rag_chunk_vector
        // 9. 更新文档版本状态 READY
        // 10. 更新文档 active_version_id
        Long documentId = ragDocumentService.saveDocument(file);

        stopWatch.stop();

        log.info("========== 4. RAG 知识库构建完成，documentId={} ==========",
                documentId);

        // ==================== 向量存储验证阶段 ====================

        log.info("========== 5. 开始获取向量记录 ==========");

        stopWatch.start("获取向量记录");

        List<VectorRecord> vectorRecordList = vectorStoreService.getAll();

        stopWatch.stop();

        log.info("向量记录总数：{}", vectorRecordList.size());

        // ==================== RAG 检索阶段 ====================

        log.info("========== 6. 开始 RAG 检索 ==========");

        // 模拟用户提问
        String query = "RAG 的核心流程包括哪些步骤？";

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

        // 将用户问题交给 Agent
        // Agent 内部通过 Tool Calling 调用 knowledgeSearch 工具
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


    /**
     * 测试 Agent 是否能够自主调用工具
     */
    @Test
    public void testAgentToolCalling() {

        // 模拟一个不需要查询知识库的问题
        String query = "1+1？";

        // 直接调用 Agent，让 LLM 自主判断是否需要使用工具
        String answer = agent.run(query);

        log.info("Agent Tool Calling 最终回答：\n{}", answer);
    }

    @Test
    public void testAgentKnowledgeSearch() {

        // 提出一个必须从知识库获取答案的问题
        String query = "RAG 的核心流程包括哪些步骤？";

        // 调用 Agent，让 LLM 判断是否使用 knowledgeSearch
        String answer = agent.run(query);

        log.info("Agent 知识库检索最终回答：\n{}", answer);
    }

    @Test
    public void testRetriever() {

        RetrievalRequest request = new RetrievalRequest();
        request.setQuery("Java AI Agent 是什么？");
        request.setTopK(5);

        List<RetrievalResult> results =
                retrieverService.retrieve(request);

        log.info("检索结果数量：{}", results.size());

        for (RetrievalResult result : results) {
            log.info("相似度：{}", result.getScore());
            log.info("内容：{}", result.getChunk().getContent());
        }
    }

    @Test
    public void testEmbedding() {

        String query = "Java AI Agent 是什么？";

        log.info("开始测试 Embedding");

        float[] vector = embeddingModelService.embed(query);

        log.info("Embedding 测试成功");
        log.info("向量维度：{}", vector.length);

        log.info("向量前 5 个值：{}",
                Arrays.toString(Arrays.copyOf(vector, 5)));
    }


    @Test
    public void testVectorStoreGetAll() {

        log.info("开始测试 VectorStore");

        List<VectorRecord> records = vectorStoreService.getAll();

        log.info("VectorStore 记录数量：{}", records.size());

        for (int i = 0; i < Math.min(records.size(), 3); i++) {

            VectorRecord record = records.get(i);

            log.info("Chunk ID：{}", record.getChunk().getId());
            log.info("Document ID：{}", record.getChunk().getDocumentId());
            log.info("向量维度：{}", record.getVector().length);
            log.info("内容：{}", record.getChunk().getContent());
        }
    }
}
