package org.example.agent.rag.retrieval;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.example.agent.rag.api.EmbeddingModelService;
import org.example.agent.rag.api.RetrieverService;
import org.example.agent.rag.api.VectorStoreService;
import org.example.agent.rag.vectorstore.VectorRecord;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 简单向量检索器
 * @since 2026/12/16
 */
@Service
@Slf4j
public class RetrieverServiceImpl implements RetrieverService {

    /**
     * Embedding文本向量化查询
     */
    @Resource(name = "qwenEmbeddingModelServiceImpl")
    private EmbeddingModelService embeddingModelService;

    /**
     * 向量存储器
     */
    @Resource
    private VectorStoreService vectorStoreService;

    /**
     * 不传则，默认取前5条
     */
    private static final int DEFAULT_TOP_K = 5;


    /**
     * 根据用户问题检索相关 Chunk，并按照相似度降序排列
     *
     * @param request 检索条件
     * @return 排序后的检索结果
     */
    @Override
    public List<RetrievalResult> retrieve(RetrievalRequest request) {

        // 将用户问题转换成向量
        float[] queryVector = embeddingModelService.embed(request.getQuery());

        // 获取向量存储中的所有记录
        List<VectorRecord> records = vectorStoreService.getAll();

        // 保存检索结果
        List<RetrievalResult> results = new ArrayList<>();

        // 遍历所有向量记录，计算相似度
        for (VectorRecord record : records) {

            // 获取 Chunk 对应的向量
            float[] vector = record.getVector();

            // 计算用户问题与 Chunk 的余弦相似度
            double score = cosineSimilarity(queryVector, vector);

            // 封装检索结果
            RetrievalResult result = new RetrievalResult(record.getChunk(), score);

            results.add(result);
        }

        // 按照相似度从高到低排序
        results.sort(Comparator.comparingDouble(RetrievalResult::getScore).reversed());
        // 获取 Top-K 结果
        int topK = Objects.isNull(request.getTopK())
                ? DEFAULT_TOP_K : request.getTopK();

        List<RetrievalResult> topResults = results.size() > topK
                ? results.subList(0, topK)
                : results;
        // 打印排序后的检索结果，观察每个 Chunk 的相似度
        for (int i = 0; i < topResults.size(); i++) {
            RetrievalResult result = topResults.get(i);

            log.info("检索排名：{}，相似度：{}，Chunk内容：{}",
                    i + 1,
                    result.getScore(),
                    result.getChunk().getContent());
        }
        return topResults;
    }


    /**
     * 计算两个向量的相似度
     *
     * @param vectorA 第一个向量
     * @param vectorB 第二个向量
     * @return 相似度
     */
    private static double cosineSimilarity(float[] vectorA, float[] vectorB) {

        // 用于保存两个向量的点积
        double dotProduct = 0;

        // 用于保存两个向量各自的模长平方
        double normA = 0;
        double normB = 0;

        // 遍历向量，计算点积和模长平方
        for (int i = 0; i < vectorA.length; i++) {
            dotProduct += vectorA[i] * vectorB[i];
            normA += vectorA[i] * vectorA[i];
            normB += vectorB[i] * vectorB[i];
        }

        // 计算向量模长
        double magnitudeA = Math.sqrt(normA);
        double magnitudeB = Math.sqrt(normB);

        // 防止零向量导致除零异常
        if (magnitudeA == 0 || magnitudeB == 0) {
            return 0;
        }

        // 返回余弦相似度
        return dotProduct / (magnitudeA * magnitudeB);
    }


    /**
     * 将检索结果转换为大模型使用的参考资料
     *
     * @param results 检索结果
     * @return 参考资料文本
     */
    @Override
    public String buildContext(List<RetrievalResult> results) {

        StringBuilder context = new StringBuilder();

        // 遍历检索结果
        for (int i = 0; i < results.size(); i++) {
            RetrievalResult result = results.get(i);

            context.append("参考资料 ")
                    .append(i + 1)
                    .append("：\n");

            context.append(result.getChunk().getContent())
                    .append("\n\n");
        }

        return context.toString();
    }
}
