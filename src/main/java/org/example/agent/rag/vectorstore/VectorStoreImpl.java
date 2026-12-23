package org.example.agent.rag.vectorstore;

import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.example.agent.api.VectorStoreService;
import org.example.agent.rag.chunk.Chunk;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 基于 MySQL 的向量存储实现
 * @since 2026/12/7
 */
@Slf4j
@Service
public class VectorStoreImpl implements VectorStoreService {

    /**
     * JDBC 操作模板。
     */
    @Resource
    private JdbcTemplate jdbcTemplate;

    /**
     * 保存 Chunk 对应的向量。
     *
     * @param record 向量记录
     */
    @Override
    public void add(VectorRecord record) {

        if (record == null || record.getChunk() == null) {
            throw new IllegalArgumentException("向量记录不能为空");
        }

        Chunk chunk = record.getChunk();

        if (chunk.getId() == null || chunk.getId().trim().isEmpty()) {
            throw new IllegalArgumentException("Chunk ID 不能为空");
        }

        float[] vector = record.getVector();

        if (vector == null || vector.length == 0) {
            throw new IllegalArgumentException("向量不能为空");
        }

        // 将 float[] 转换为二进制数据，存储到 MySQL MEDIUMBLOB。
        byte[] embeddingBytes = floatArrayToBytes(vector);

        String sql = """
                INSERT INTO rag_chunk_vector (chunk_id, embedding)
                VALUES (?, ?)
                """;

        jdbcTemplate.update(
                sql,
                Long.valueOf(chunk.getId()),
                embeddingBytes
        );

        log.debug("向量保存成功，chunkId={}", chunk.getId());
    }

    /**
     * 查询当前所有已发布文档版本的向量记录。
     *
     * @return 向量记录集合
     */
    @Override
    public List<VectorRecord> getAll() {

        String sql = """
                SELECT
                    c.id AS chunk_id,
                    v.document_id,
                    v.file_name,
                    c.content,
                    cv.embedding
                FROM rag_chunk_vector cv
                INNER JOIN rag_chunk c
                    ON cv.chunk_id = c.id
                INNER JOIN rag_document_version v
                    ON c.version_id = v.id
                INNER JOIN rag_document d
                    ON v.document_id = d.id
                   AND d.active_version_id = v.id
                WHERE v.status = 'READY'
                ORDER BY c.id ASC
                """;

        return jdbcTemplate.query(sql, (rs, rowNum) -> {

            // 还原 Chunk 对象。
            Chunk chunk = new Chunk();
            chunk.setId(String.valueOf(rs.getLong("chunk_id")));
            chunk.setDocumentId(String.valueOf(rs.getLong("document_id")));
            chunk.setContent(rs.getString("content"));

            // 将数据库中的二进制向量还原为 float[]。
            byte[] embeddingBytes = rs.getBytes("embedding");
            float[] vector = bytesToFloatArray(embeddingBytes);

            // 组装向量记录。
            return new VectorRecord(chunk, vector);
        });
    }

    /**
     * 将 float[] 转换为 byte[]。
     *
     * 每个 float 占用 4 个字节。
     *
     * @param vector 原始向量
     * @return 二进制数据
     */
    private byte[] floatArrayToBytes(float[] vector) {

        ByteBuffer buffer = ByteBuffer
                .allocate(vector.length * Float.BYTES)
                .order(ByteOrder.BIG_ENDIAN);

        for (float value : vector) {
            buffer.putFloat(value);
        }

        return buffer.array();
    }

    /**
     * 将 byte[] 还原为 float[]。
     *
     * @param bytes 二进制数据
     * @return 原始向量
     */
    private float[] bytesToFloatArray(byte[] bytes) {

        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException("数据库向量数据不能为空");
        }

        if (bytes.length % Float.BYTES != 0) {
            throw new IllegalArgumentException("向量二进制数据长度不正确");
        }

        ByteBuffer buffer = ByteBuffer
                .wrap(bytes)
                .order(ByteOrder.BIG_ENDIAN);

        float[] vector = new float[bytes.length / Float.BYTES];

        for (int i = 0; i < vector.length; i++) {
            vector[i] = buffer.getFloat();
        }

        return vector;
    }
}
