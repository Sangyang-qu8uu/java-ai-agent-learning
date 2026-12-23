
package org.example.agent.rag.loader;

import org.example.agent.rag.document.Document;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description TXT 文档加载器，负责从资源目录读取文本并封装为 Document
 * @since 2026/12/14
 */
public class TextFileDocumentLoader {

    /**
     * 从 classpath 资源目录加载 TXT 文件。
     *
     * @param resourcePath 资源文件路径，例如 rag/java-agent-intro.txt
     * @return 加载后的 Document 对象
     */
    public static Document load(String resourcePath) {

        // 校验资源路径
        if (resourcePath == null || resourcePath.trim().isEmpty()) {
            throw new IllegalArgumentException("资源文件路径不能为空");
        }

        // 使用类加载器读取资源文件
        try (InputStream inputStream = TextFileDocumentLoader.class.getClassLoader().getResourceAsStream(resourcePath)) {

            // 检查文件是否存在
            if (inputStream == null) {
                throw new IllegalArgumentException("资源文件不存在：" + resourcePath);
            }

            // 使用 UTF-8 读取文件内容
            String content = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);

            // 构建文档元数据
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("source", resourcePath);
            metadata.put("type", "txt");

            // 将读取的内容封装为 Document
            return new Document(resourcePath, content, metadata);

        } catch (IOException e) {
            throw new RuntimeException("读取资源文件失败：" + resourcePath, e);
        }
    }

    /**
     * 从 MySQL 读取的文件字节内容加载文档。
     *
     * @param fileContent 文件字节内容
     * @param fileName    文件名称
     * @return RAG 文档对象
     */
    public static Document load(byte[] fileContent, String fileName) {

        if (fileContent == null || fileContent.length == 0) {
            throw new IllegalArgumentException("文件内容不能为空");
        }

        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("文件名称不能为空");
        }

        // 将 TXT 文件的字节内容转换为 UTF-8 字符串
        String content = new String(fileContent, StandardCharsets.UTF_8);

        // 构建文档元数据
        Map<String, Object> metadata = Map.of(
                "source", fileName,
                "type", "txt"
        );

        return new Document(fileName, content, metadata);
    }
}
