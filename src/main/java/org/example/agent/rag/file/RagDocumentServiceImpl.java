
package org.example.agent.rag.file;

import jakarta.annotation.Resource;
import org.example.agent.api.RagDocumentService;
import org.example.agent.rag.chunk.Chunk;
import org.example.agent.rag.document.Document;
import org.example.agent.rag.embedding.RagEmbeddingIndexServiceImpl;
import org.example.agent.rag.loader.TextFileDocumentLoader;
import org.example.agent.rag.splitter.TextSplitter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description RAG 知识库文档管理服务实现类，负责文件上传、文档解析、文本切分和向量索引
 * @since 2026/12/20
 */
@Service
public class RagDocumentServiceImpl implements RagDocumentService {

    @Resource
    private JdbcTemplate jdbcTemplate;

    /**
     * 向量索引服务。
     */
    @Resource
    private RagEmbeddingIndexServiceImpl ragEmbeddingIndexService;

    /**
     * 上传文档并同步完成 Chunk 和 Embedding 入库。
     *
     * @param file 用户上传的文件
     * @return 文档主表 ID
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveDocument(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传文件不能为空");
        }

        try {
            // 1. 获取安全的文件名称
            String fileName = getSafeFileName(file.getOriginalFilename());

            // 2. 当前阶段只支持 TXT
            validateFileType(fileName);

            // 3. 读取上传文件内容
            byte[] fileContent = file.getBytes();

            // 4. 计算文件 SHA-256
            String contentHash = calculateSha256(fileContent);

            // 5. 获取 MIME 类型
            String mimeType = file.getContentType();

            if (mimeType == null || mimeType.isBlank()) {
                mimeType = "text/plain";
            }

            // 6. 创建文档业务标识
            String docKey = UUID.randomUUID()
                    .toString()
                    .replace("-", "");

            // 7. 保存文档主表
            Long documentId = insertDocument(docKey, fileName);

            // 8. 保存文档版本和原始文件
            Long versionId = insertDocumentVersion(
                    documentId,
                    fileName,
                    mimeType,
                    fileContent.length,
                    contentHash,
                    fileContent
            );

            // 9. 从 MySQL 读取原始文件
            byte[] sourceContent = loadSourceContent(versionId);

            // 10. 加载文档
            Document document = TextFileDocumentLoader.load(
                    sourceContent,
                    fileName
            );

            // 11. 文档切分
            TextSplitter textSplitter = new TextSplitter(300, 0);

            List<Chunk> chunks = textSplitter.split(document);

            if (chunks == null || chunks.isEmpty()) {
                throw new IllegalStateException(
                        "文档解析完成，但没有生成有效的 Chunk"
                );
            }

            // 12. 将 Chunk 保存到 rag_chunk
            saveChunks(versionId, chunks);

            // 13. 读取数据库中的 Chunk，生成 Embedding 并保存向量
            ragEmbeddingIndexService.indexVersion(versionId);

            // 14. 所有 Chunk 和向量都成功保存后，更新版本状态
            updateVersionStatus(versionId, "READY");

            // 15. 返回文档主表 ID
            return documentId;

        } catch (IOException e) {
            throw new RuntimeException("读取上传文件失败", e);
        }
    }

    /**
     * 获取安全的文件名称。
     *
     * @param originalFileName 原始文件名称
     * @return 文件名称
     */
    private String getSafeFileName(String originalFileName) {

        if (originalFileName == null || originalFileName.isBlank()) {
            throw new IllegalArgumentException("文件名称不能为空");
        }

        // 兼容 Windows 和 Linux 路径分隔符
        String fileName = originalFileName.replace("\\", "/");

        int index = fileName.lastIndexOf("/");

        if (index >= 0) {
            fileName = fileName.substring(index + 1);
        }

        if (fileName.isBlank()) {
            throw new IllegalArgumentException("无效的文件名称");
        }

        return fileName;
    }

    /**
     * 校验上传文件类型。
     *
     * @param fileName 文件名称
     */
    private void validateFileType(String fileName) {

        if (!fileName.toLowerCase().endsWith(".txt")) {
            throw new IllegalArgumentException("当前仅支持 TXT 文件");
        }
    }

    /**
     * 保存文档主表。
     *
     * @param docKey 文档业务标识
     * @param title  文档标题
     * @return 文档 ID
     */
    private Long insertDocument(String docKey, String title) {

        String sql = """
                INSERT INTO rag_document
                (doc_key, title, source_type, created_at, updated_at)
                VALUES (?, ?, ?, NOW(), NOW())
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {

            PreparedStatement ps = connection.prepareStatement(
                    sql,
                    Statement.RETURN_GENERATED_KEYS
            );

            ps.setString(1, docKey);
            ps.setString(2, title);
            ps.setString(3, "TXT");

            return ps;

        }, keyHolder);

        if (keyHolder.getKey() == null) {
            throw new RuntimeException("保存文档信息失败，未获取到文档ID");
        }

        return keyHolder.getKey().longValue();
    }

    /**
     * 保存文档版本和原始文件。
     *
     * @param documentId  文档 ID
     * @param fileName    文件名称
     * @param mimeType    MIME 类型
     * @param fileSize    文件大小
     * @param contentHash 文件摘要
     * @param fileContent 原始文件内容
     * @return 文档版本 ID
     */
    private Long insertDocumentVersion(
            Long documentId,
            String fileName,
            String mimeType,
            long fileSize,
            String contentHash,
            byte[] fileContent) {

        String sql = """
                INSERT INTO rag_document_version
                (document_id, version_no, file_name, mime_type,
                 file_size, content_hash, source_content, status, created_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, NOW())
                """;

        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {

            PreparedStatement ps = connection.prepareStatement(
                    sql,
                    Statement.RETURN_GENERATED_KEYS
            );

            ps.setLong(1, documentId);
            ps.setInt(2, 1);
            ps.setString(3, fileName);
            ps.setString(4, mimeType);
            ps.setLong(5, fileSize);
            ps.setString(6, contentHash);
            ps.setBytes(7, fileContent);
            ps.setString(8, "PROCESSING");

            return ps;

        }, keyHolder);

        if (keyHolder.getKey() == null) {
            throw new RuntimeException("保存文档版本失败，未获取到版本ID");
        }

        return keyHolder.getKey().longValue();
    }

    /**
     * 根据版本 ID 读取 MySQL 中的原始文件内容。
     *
     * @param versionId 文档版本 ID
     * @return 原始文件字节
     */
    private byte[] loadSourceContent(Long versionId) {

        String sql = """
                SELECT source_content
                FROM rag_document_version
                WHERE id = ?
                """;

        return jdbcTemplate.queryForObject(
                sql,
                (rs, rowNum) -> rs.getBytes("source_content"),
                versionId
        );
    }

    /**
     * 批量保存 Chunk。
     *
     * @param versionId 文档版本 ID
     * @param chunks    Chunk 列表
     */
    private void saveChunks(Long versionId, List<Chunk> chunks) {

        String sql = """
                INSERT INTO rag_chunk
                (version_id, chunk_index, content, content_hash, created_at)
                VALUES (?, ?, ?, ?, NOW())
                """;

        List<Object[]> batchArgs = new java.util.ArrayList<>();

        for (int i = 0; i < chunks.size(); i++) {

            Chunk chunk = chunks.get(i);

            String contentHash = calculateSha256(
                    chunk.getContent().getBytes(
                            java.nio.charset.StandardCharsets.UTF_8
                    )
            );

            batchArgs.add(new Object[]{
                    versionId,
                    i,
                    chunk.getContent(),
                    contentHash
            });
        }

        jdbcTemplate.batchUpdate(sql, batchArgs);
    }

    /**
     * 更新文档版本状态。
     *
     * @param versionId 文档版本 ID
     * @param status    目标状态
     */
    private void updateVersionStatus(Long versionId, String status) {

        String sql = """
                UPDATE rag_document_version
                SET status = ?
                WHERE id = ?
                """;

        int rows = jdbcTemplate.update(sql, status, versionId);

        if (rows != 1) {
            throw new RuntimeException("更新文档版本状态失败");
        }
    }

    /**
     * 计算 SHA-256 摘要。
     *
     * @param content 文件或文本内容
     * @return SHA-256 十六进制字符串
     */
    private String calculateSha256(byte[] content) {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hashBytes = digest.digest(content);

            return HexFormat.of().formatHex(hashBytes);

        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("计算 SHA-256 摘要失败", e);
        }
    }

    /**
     * 将完成向量化的文档版本设置为当前有效版本。
     *
     * @param documentId 文档主表 ID
     * @param versionId  文档版本 ID
     */
    private void updateActiveVersion(Long documentId, Long versionId) {

        String sql = """
            UPDATE rag_document
            SET active_version_id = ?, updated_at = NOW()
            WHERE id = ?
            """;

        int rows = jdbcTemplate.update(sql, versionId, documentId);

        if (rows != 1) {
            throw new RuntimeException("发布文档版本失败");
        }
    }
}
