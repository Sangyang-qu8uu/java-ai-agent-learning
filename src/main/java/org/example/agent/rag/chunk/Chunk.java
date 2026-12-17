package org.example.agent.rag.chunk;

import lombok.*;

import java.util.Map;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description RAG 文本片段数据模型，用于保存切分后的文本及原始文档信息
 * @since 2026/12/14
 */
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class Chunk {

    /**
     * Chunk 唯一标识
     */
    private String id;

    /**
     * 原始文档ID
     */
    private String documentId;

    /**
     * Chunk内容
     */
    private String content;

    /**
     * 文档附加元数据，例如来源文件、文档类型等
     */
    private Map<String, Object> metadata;

}
