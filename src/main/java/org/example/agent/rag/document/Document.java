
package org.example.agent.rag.document;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description RAG 文档数据模型，用于统一封装文档内容和元数据
 * @since 2026/12/14
 */
@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class Document {

    /**
     * 文档唯一标识
     */
    private String id;

    /**
     * 文档文本内容
     */
    private String content;

    /**
     * 文档附加元数据，例如来源文件、文档类型等
     */
    private Map<String, Object> metadata;
}
