package org.example.agent.rag.splitter;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.agent.rag.chunk.Chunk;
import org.example.agent.rag.document.Document;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 文档文本切分器
 * @since 2026/12/7
 */
@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class TextSplitter {

    /**
     * 每个 Chunk 的最大字符数
     */
    private int chunkSize;

    /**
     * 相邻 Chunk 之间重叠的字符数
     */
    private int overlap;

    /**
     * 将 Document 切分成多个 Chunk
     *
     * @param document 原始文档
     * @return 切分后的 Chunk 集合
     */
    public List<Chunk> split(Document document) {

        List<Chunk> chunks = new ArrayList<>();

        String content = document.getContent();

        int start = 0;

        while (start < content.length()) {

            // 计算当前 Chunk 的结束位置
            int end = Math.min(start + chunkSize, content.length());

            // 截取当前 Chunk 的文本
            String chunkContent = content.substring(start, end);

            // 创建 Chunk，并保留原始文档的 Metadata
            Chunk chunk = new Chunk(
                    UUID.randomUUID().toString(),
                    document.getId(),
                    chunkContent,
                    document.getMetadata()
            );

            chunks.add(chunk);

            // 已经处理到文本末尾，结束循环
            if (end == content.length()) {
                break;
            }

            // 下一个 Chunk 从重叠区域开始
            start = end - overlap;
        }

        return chunks;
    }
}
