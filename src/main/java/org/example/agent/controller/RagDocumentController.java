package org.example.agent.controller;

import jakarta.annotation.Resource;
import org.example.agent.api.RagDocumentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description RAG 知识库文档上传控制器
 * @since 2026/12/20
 */
@RestController
@RequestMapping("/api/rag/documents")
public class RagDocumentController {

    /**
     * 文档管理服务
     */
    @Resource
    private RagDocumentService ragDocumentService;

    /**
     * 上传知识库文档
     *
     * @param file 用户上传的文件
     * @return 上传结果
     */
    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> upload(
            @RequestParam("file") MultipartFile file) {

        Map<String, Object> result = new HashMap<>();

        // 校验文件是否为空
        if (file == null || file.isEmpty()) {
            result.put("success", false);
            result.put("message", "上传文件不能为空");

            return ResponseEntity.badRequest().body(result);
        }

        // 调用文档服务，保存文件到 MySQL
        Long documentId = ragDocumentService.saveDocument(file);

        result.put("success", true);
        result.put("documentId", documentId);
        result.put("fileName", file.getOriginalFilename());
        result.put("fileSize", file.getSize());
        result.put("message", "文件上传成功");

        return ResponseEntity.ok(result);
    }
}
