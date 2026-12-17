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

import java.util.List;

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

    @Resource
    private EmbeddingModelService embeddingModelService;

    @Resource
    private Agent agent;

    @Test
    public void test1() {
        //加载resources下面的rag文件java-agent-intro.txt
        Document document = TextFileDocumentLoader.load("rag/java-agent-intro.txt");

        //构造TextSplitter，具体参数自定义
        TextSplitter textSplitter = new TextSplitter(40, 0);

        //分割document为多个chunk
        List<Chunk> chunkList = textSplitter.split(document);

        //保存向量记录
        for (Chunk chunk : chunkList) {
            //生成文本向量
            float[] embed = embeddingModelService.embed(chunk.getContent());
            VectorRecord record = new VectorRecord(chunk, embed);
            vectorStoreService.add(record);
        }

        //获取所有向量记录
        List<VectorRecord> vectorRecordList = vectorStoreService.getAll();
        log.info("获取所有向量记录：{}",vectorRecordList);

        // ==================== RAG 检索阶段 ====================

        // 模拟用户提问
        String query = "Memory是啥？";

        // 根据用户问题检索相关 Chunk
        RetrievalRequest request=new RetrievalRequest();
        request.setQuery(query);
        List<RetrievalResult> results = retrieverService.retrieve(request);

        // 输出检索结果
        for (RetrievalResult result : results) {
            log.info("检索内容：{}", result.getChunk().getContent());
            log.info("相似度分数：{}", result.getScore());
        }
        // 将检索结果转换为大模型使用的参考资料
        String context = retrieverService.buildContext(results);

        // 输出 RAG 上下文
        log.info("RAG 上下文：{}", context);

        //模拟使用RAG+Agent提问
        String message = agent.runWithRag(query);
        log.info(message);
    }
}
