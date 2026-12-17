
package org.example.agent.rag.splitter;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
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
 * @since 2026/12/17
 */
@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Slf4j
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

        // 优先按照空行切分段落
        String[] paragraphs = content.split("\\R\\s*\\R");

        for (String paragraph : paragraphs) {

            paragraph = paragraph.trim();

            // 跳过空段落
            if (paragraph.isEmpty()) {
                continue;
            }

            // 段落长度没有超过限制，直接生成 Chunk
            if (paragraph.length() <= chunkSize) {
                chunks.add(createChunk(document, paragraph));
                continue;
            }

            // 超长段落进一步按照句子切分
            chunks.addAll(splitParagraph(document, paragraph));
        }

        return chunks;
    }

    /**
     * 按句子边界切分超长段落
     *
     * @param document 原始文档
     * @param paragraph 当前段落
     * @return 切分后的 Chunk 集合
     */
    private List<Chunk> splitParagraph(Document document, String paragraph) {
        log.info("进入超长段落切分，段落内容：{}", paragraph);
        List<Chunk> chunks = new ArrayList<>();

        // 按照中文和英文常见句末标点切分，并保留标点
        String[] sentences = paragraph.split("(?<=[。！？.!?])");

        StringBuilder currentChunk = new StringBuilder();

        for (String sentence : sentences) {

            sentence = sentence.trim();

            if (sentence.isEmpty()) {
                continue;
            }

            // 当前句子本身超过最大长度，先保存已有内容，再单独切分
            if (sentence.length() > chunkSize) {

                if (!currentChunk.isEmpty()) {
                    chunks.add(createChunk(document, currentChunk.toString()));
                    currentChunk.setLength(0);
                }

                chunks.addAll(splitLongSentence(document, sentence));
                continue;
            }

            // 如果加入当前句子后超过限制，先保存已有 Chunk
            if (currentChunk.length() + sentence.length() > chunkSize) {
                chunks.add(createChunk(document, currentChunk.toString()));
                currentChunk.setLength(0);
            }

            // 同一段落内的短句可以组合
            currentChunk.append(sentence);
        }

        // 保存最后剩余的内容
        if (!currentChunk.isEmpty()) {
            chunks.add(createChunk(document, currentChunk.toString()));
        }

        return chunks;
    }

    /**
     * 对单个超长句子按照固定长度切分
     *
     * @param document 原始文档
     * @param sentence 超长句子
     * @return 切分后的 Chunk 集合
     */
    private List<Chunk> splitLongSentence(Document document, String sentence) {

        List<Chunk> chunks = new ArrayList<>();

        int start = 0;

        while (start < sentence.length()) {

            int end = Math.min(start + chunkSize, sentence.length());

            // 如果剩余内容只有一个句末标点，则将标点合并到当前 Chunk
            if (end == sentence.length() - 1
                    && "。！？.!?".indexOf(sentence.charAt(end)) >= 0) {
                end++;
            }

            String chunkContent = sentence.substring(start, end);

            chunks.add(createChunk(document, chunkContent));

            if (end == sentence.length()) {
                break;
            }

            start = end - overlap;
        }

        return chunks;
    }

    /**
     * 创建 Chunk，并继承原始文档的 Metadata
     *
     * @param document 原始文档
     * @param content Chunk 文本内容
     * @return Chunk 对象
     */
    private Chunk createChunk(Document document, String content) {
        return new Chunk(
                UUID.randomUUID().toString(),
                document.getId(),
                content,
                document.getMetadata()
        );
    }
}
