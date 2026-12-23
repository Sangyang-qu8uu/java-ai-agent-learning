
package org.example.agent.rag.embedding;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;
import com.openai.models.embeddings.EmbeddingCreateParams;
import com.openai.models.embeddings.EmbeddingModel;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.example.agent.api.EmbeddingModelService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 基于 Qwen Embedding 模型的文本向量化实现
 * @since 2026/12/17
 */
@Service
@Slf4j
public class QwenEmbeddingModelServiceImpl implements EmbeddingModelService {

    /** Qwen Embedding 模型名称 */
    private static final String MODEL_NAME = "text-embedding-v4";

    /** 向量维度 */
    private static final int DIMENSION = 1024;

    /** 每批最大文本数量 */
    private static final int BATCH_SIZE = 10;

    /** 百炼 OpenAI 兼容接口地址 */
    private static final String BASE_URL =
            "https://dashscope.aliyuncs.com/compatible-mode/v1";

    /** OpenAI 兼容客户端 */
    private final OpenAIClient client;

    /** 统一管理的 Embedding 线程池 */
    @Resource(name = "embeddingExecutor")
    private ExecutorService embeddingExecutor;

    public QwenEmbeddingModelServiceImpl() {

        // 从环境变量获取百炼 API Key
        String apiKey = System.getenv("DASHSCOPE_API_KEY");

        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("未配置 DASHSCOPE_API_KEY");
        }

        // 创建 Embedding 专用客户端
        this.client = OpenAIOkHttpClient.builder()
                .apiKey(apiKey)
                .baseUrl(BASE_URL)
                .maxRetries(0)
                .build();
    }

    /**
     * 将单条文本转换为 Qwen Embedding 向量
     *
     * @param text 原始文本
     * @return 文本对应的向量
     */
    @Override
    public float[] embed(String text) {

        EmbeddingCreateParams params = EmbeddingCreateParams.builder()
                .model(EmbeddingModel.of(MODEL_NAME))
                .input(text)
                .dimensions((long) DIMENSION)
                .encodingFormat(EmbeddingCreateParams.EncodingFormat.FLOAT)
                .build();


        com.openai.models.embeddings.CreateEmbeddingResponse response=null;
        List<Float> embedding=null;
        try {
            response = client.embeddings().create(params);
            // 获取模型返回的向量
            embedding = response.data().get(0).embedding();
            return convertToFloatArray(embedding);
        } catch (Exception e) {
            log.error("Qwen Embedding API 调用失败", e);
            throw e;
        }
    }

    /**
     * 并发批量将文本转换为 Qwen Embedding 向量
     *
     * @param texts 原始文本列表
     * @return 与输入文本顺序对应的向量列表
     */
    @Override
    public List<float[]> embed(List<String> texts) {

        // 保存每个批次的异步任务
        List<Future<List<float[]>>> futures = new ArrayList<>();

        // 保存最终向量结果
        List<float[]> vectors = new ArrayList<>();

        // 第一阶段：拆分批次并提交任务
        for (int start = 0; start < texts.size(); start += BATCH_SIZE) {

            // 计算当前批次结束位置
            int end = Math.min(start + BATCH_SIZE, texts.size());

            // 获取当前批次文本
            List<String> batchTexts = new ArrayList<>(
                    texts.subList(start, end)
            );

            // 提交批量 Embedding 请求任务
            Future<List<float[]>> future = embeddingExecutor.submit(
                    () -> embedBatch(batchTexts)
            );

            futures.add(future);
        }

        // 第二阶段：按照提交顺序获取结果
        for (Future<List<float[]>> future : futures) {
            try {

                // 等待当前批次完成并获取向量
                List<float[]> batchVectors = future.get();

                vectors.addAll(batchVectors);

            } catch (InterruptedException e) {

                // 恢复线程中断状态
                Thread.currentThread().interrupt();

                throw new IllegalStateException(
                        "等待 Embedding 任务完成时被中断", e
                );

            } catch (ExecutionException e) {

                // 获取实际任务异常
                Throwable cause = e.getCause();

                if (cause instanceof RuntimeException runtimeException) {
                    throw runtimeException;
                }

                throw new IllegalStateException(
                        "Embedding 批量处理失败", cause
                );
            }
        }

        return vectors;
    }

    /**
     * 执行单个批次的 Embedding API 请求
     *
     * @param batchTexts 当前批次文本
     * @return 当前批次对应的向量列表
     */
    private List<float[]> embedBatch(List<String> batchTexts) {

        // 构建批量 Embedding 请求
        EmbeddingCreateParams params = EmbeddingCreateParams.builder()
                .model(EmbeddingModel.of(MODEL_NAME))
                .inputOfArrayOfStrings(batchTexts)
                .dimensions((long) DIMENSION)
                .encodingFormat(EmbeddingCreateParams.EncodingFormat.FLOAT)
                .build();

        // 发送真正的 HTTP 请求
        var response = client.embeddings().create(params);

        // 根据返回的 index 排序，保证向量与输入文本对应
        var embeddings = response.data().stream()
                .sorted(Comparator.comparingLong(item -> item.index()))
                .toList();

        // 转换模型返回的向量
        List<float[]> vectors = new ArrayList<>();

        for (var embedding : embeddings) {
            vectors.add(convertToFloatArray(embedding.embedding()));
        }

        return vectors;
    }

    /**
     * 将模型返回的数值列表转换为 float[]
     *
     * @param embedding 模型返回的向量
     * @return float 类型向量
     */
    private float[] convertToFloatArray(List<Float> embedding) {

        float[] vector = new float[embedding.size()];

        for (int i = 0; i < embedding.size(); i++) {
            vector[i] = embedding.get(i).floatValue();
        }

        return vector;
    }
}
