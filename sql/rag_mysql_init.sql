
-- ============================================================
-- Copyright (c) 2025 Your Company, Inc. All rights reserved.
--
-- @author sang
-- @version 1.0
-- @description RAG知识库MySQL数据库初始化脚本
-- @since 2026/12/19
--
-- 数据库：java_agent
-- 功能：创建RAG知识库相关数据表
-- ============================================================


-- ============================================================
-- 1. 创建数据库
-- ============================================================

CREATE DATABASE IF NOT EXISTS java_agent
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE java_agent;


-- ============================================================
-- 2. 文档主表：rag_document
-- 作用：管理知识文档的基本信息
-- ============================================================

CREATE TABLE IF NOT EXISTS rag_document
(
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',

    doc_key VARCHAR(128) NOT NULL COMMENT '文档唯一标识',

    title VARCHAR(255) NOT NULL COMMENT '文档标题',

    source_type VARCHAR(32) NOT NULL COMMENT '文档类型：MARKDOWN、TXT、PDF、DOCX等',

    active_version_id BIGINT UNSIGNED DEFAULT NULL COMMENT '当前生效的文档版本ID',

    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT '文档状态：ACTIVE、DELETED',

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',

    PRIMARY KEY (id),

    UNIQUE KEY uk_doc_key (doc_key),

    KEY idx_active_version_id (active_version_id),

    KEY idx_status (status)

) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
    COMMENT = 'RAG知识文档表';


-- ============================================================
-- 3. 文档版本表：rag_document_version
-- 作用：保存文档的不同版本及原始文件内容
-- ============================================================

CREATE TABLE IF NOT EXISTS rag_document_version
(
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',

    document_id BIGINT UNSIGNED NOT NULL COMMENT '所属文档ID',

    version_no INT UNSIGNED NOT NULL COMMENT '文档版本号',

    file_name VARCHAR(255) NOT NULL COMMENT '原始文件名称',

    mime_type VARCHAR(128) DEFAULT NULL COMMENT '文件MIME类型',

    file_size BIGINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '文件大小，单位字节',

    content_hash CHAR(64) NOT NULL COMMENT '原始文件SHA-256摘要',

    source_content LONGBLOB NOT NULL COMMENT '原始文件内容，文本按UTF-8字节保存',

    embedding_model VARCHAR(128) DEFAULT NULL COMMENT 'Embedding模型名称',

    embedding_dimension INT UNSIGNED DEFAULT NULL COMMENT 'Embedding向量维度',

    status VARCHAR(32) NOT NULL DEFAULT 'PROCESSING'
        COMMENT '版本状态：PROCESSING、READY、PUBLISHED、FAILED、ARCHIVED',

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    published_at DATETIME DEFAULT NULL COMMENT '发布时间',

    PRIMARY KEY (id),

    UNIQUE KEY uk_document_version (document_id, version_no),

    KEY idx_document_status (document_id, status),

    CONSTRAINT fk_version_document
        FOREIGN KEY (document_id)
            REFERENCES rag_document (id)
            ON DELETE RESTRICT
            ON UPDATE RESTRICT

) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
    COMMENT = 'RAG文档版本表';


-- ============================================================
-- 4. 文本分块表：rag_chunk
-- 作用：保存文档经过TextSplitter切分后的文本
-- ============================================================

CREATE TABLE IF NOT EXISTS rag_chunk
(
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',

    version_id BIGINT UNSIGNED NOT NULL COMMENT '所属文档版本ID',

    chunk_index INT UNSIGNED NOT NULL COMMENT '当前分块在文档中的顺序',

    content TEXT NOT NULL COMMENT '分块文本内容',

    content_hash CHAR(64) NOT NULL COMMENT '分块内容SHA-256摘要',

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    PRIMARY KEY (id),

    UNIQUE KEY uk_version_chunk (version_id, chunk_index),

    KEY idx_version_id (version_id),

    CONSTRAINT fk_chunk_version
        FOREIGN KEY (version_id)
            REFERENCES rag_document_version (id)
            ON DELETE RESTRICT
            ON UPDATE RESTRICT

) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
    COMMENT = 'RAG文本分块表';


-- ============================================================
-- 5. 向量表：rag_chunk_vector
-- 作用：保存每个Chunk对应的Embedding向量
-- ============================================================

CREATE TABLE IF NOT EXISTS rag_chunk_vector
(
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',

    chunk_id BIGINT UNSIGNED NOT NULL COMMENT '对应的Chunk ID',

    embedding MEDIUMBLOB NOT NULL COMMENT 'Embedding向量二进制数据',

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    PRIMARY KEY (id),

    UNIQUE KEY uk_chunk_id (chunk_id),

    CONSTRAINT fk_vector_chunk
        FOREIGN KEY (chunk_id)
            REFERENCES rag_chunk (id)
            ON DELETE RESTRICT
            ON UPDATE RESTRICT

) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
    COMMENT = 'RAG向量存储表';


-- ============================================================
-- 6. 查看创建结果
-- ============================================================

SHOW TABLES;

SHOW CREATE TABLE rag_document;

SHOW CREATE TABLE rag_document_version;

SHOW CREATE TABLE rag_chunk;

SHOW CREATE TABLE rag_chunk_vector;
