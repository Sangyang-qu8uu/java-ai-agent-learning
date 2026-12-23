
package org.example.agent.rag.embedding;

import jakarta.annotation.Resource;
import org.example.agent.api.EmbeddingModelService;
import org.example.agent.api.VectorStoreService;
import org.example.agent.rag.chunk.Chunk;
import org.example.agent.rag.vectorstore.VectorRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description RAG 文档向量索引服务，负责读取 Chunk、生成 Embedding 并持久化向量
 * @since 2026/12/20
 */
@Service
public class RagEmbeddingIndexServiceImpl {

    /**
     * Embedding 模型服务。
     * 明确使用 Qwen Embedding 实现。
     */
    @Resource(name = "qwenEmbeddingModelServiceImpl")
    private EmbeddingModelService embeddingModelService;

    /**
     * 向量存储服务。
     */
    @Resource
    private VectorStoreService vectorStoreService;

    /**
     * JDBC 操作对象。
     */
    @Resource
    private JdbcTemplate jdbcTemplate;

    /**
     * 根据文档版本生成向量并保存。
     *
     * @param versionId 文档版本 ID
     */
    public void indexVersion(Long versionId) {

        if (versionId == null) {
            throw new IllegalArgumentException("文档版本 ID 不能为空");
        }

        // 1. 从 MySQL 查询当前版本的所有 Chunk
        List<ChunkData> chunkDataList = loadChunks(versionId);

        if (chunkDataList.isEmpty()) {
            throw new IllegalStateException("当前文档版本没有可生成向量的 Chunk");
        }

        // 2. 提取所有 Chunk 文本
        List<String> texts = chunkDataList.stream()
                .map(ChunkData::content)
                .toList();

        // 3. 调用 Qwen Embedding 批量生成向量
        List<float[]> vectors = embeddingModelService.embed(texts);

        // 4. 校验模型返回结果
        if (vectors == null || vectors.size() != chunkDataList.size()) {
            throw new IllegalStateException(
                    "Embedding 返回的向量数量与 Chunk 数量不一致"
            );
        }

        // 5. 将 Chunk 和对应的向量保存到 MySQL
        for (int i = 0; i < chunkDataList.size(); i++) {

            ChunkData data = chunkDataList.get(i);
            float[] vector = vectors.get(i);

            if (vector == null || vector.length != 1024) {
                throw new IllegalStateException(
                        "Embedding 向量维度错误，期望 1024，实际：" +
                                (vector == null ? 0 : vector.length)
                );
            }

            // 使用数据库生成的 Chunk ID，而不是原来的 UUID
            Chunk chunk = new Chunk(
                    String.valueOf(data.chunkId()),
                    String.valueOf(data.documentId()),
                    data.content(),
                    Map.of(
                            "source", data.fileName(),
                            "type", "txt"
                    )
            );

            VectorRecord record = new VectorRecord(chunk, vector);

            // 保存向量记录
            vectorStoreService.add(record);
        }
    }

    /**
     * 从 MySQL 查询指定版本的 Chunk。
     *
     * @param versionId 文档版本 ID
     * @return Chunk 数据列表
     */
    private List<ChunkData> loadChunks(Long versionId) {

        String sql = """
                SELECT
                    c.id AS chunk_id,
                    v.document_id,
                    v.file_name,
                    c.content
                FROM rag_chunk c
                INNER JOIN rag_document_version v
                    ON c.version_id = v.id
                WHERE c.version_id = ?
                ORDER BY c.chunk_index ASC
                """;

        return jdbcTemplate.query(
                sql,
                (rs, rowNum) -> new ChunkData(
                        rs.getLong("chunk_id"),
                        rs.getLong("document_id"),
                        rs.getString("file_name"),
                        rs.getString("content")
                ),
                versionId
        );
    }

    /**
     * 当前版本 Chunk 的数据库查询结果。
     *
     * @param chunkId    Chunk 数据库主键
     * @param documentId 文档主表 ID
     * @param fileName   原始文件名称
     * @param content    Chunk 文本
     */
    private record ChunkData(
            Long chunkId,
            Long documentId,
            String fileName,
            String content
    ) {
    }
}
