package org.example.agent.api;

import org.springframework.web.multipart.MultipartFile;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description RAG 知识库文档管理服务接口
 * @since 2026/12/20
 */
public interface RagDocumentService {

    /**
     * 保存上传的知识库文档
     *
     * @param file 用户上传的文件
     * @return 文档ID
     */
    Long saveDocument(MultipartFile file);
}
