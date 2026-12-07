
package org.example.agent.memory;

import org.example.agent.model.ModelMessage;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 对话记忆管理类，负责保存和读取不同用户、不同会话的聊天记录
 * @since 2026/12/7
 */
public class ChatMemory {

    /**
     * 第一层 Key：用户 ID
     * 第二层 Key：会话 ID
     * Value：当前会话的聊天记录
     */
    private final ConcurrentHashMap<String,
            ConcurrentHashMap<String, List<ModelMessage>>> memory =
            new ConcurrentHashMap<>();

    /**
     * 获取指定用户、指定会话的历史消息。
     *
     * @param userId 用户 ID
     * @param conversationId 会话 ID
     * @return 历史消息副本
     */
    public List<ModelMessage> getMessages(String userId, String conversationId) {

        ConcurrentHashMap<String, List<ModelMessage>> userMemory =
                memory.get(userId);

        if (userMemory == null) {
            return new ArrayList<>();
        }

        List<ModelMessage> messages = userMemory.get(conversationId);

        if (messages == null) {
            return new ArrayList<>();
        }

        // 同步复制，避免读取过程中发生并发修改
        synchronized (messages) {
            return new ArrayList<>(messages);
        }
    }

    /**
     * 获取指定用户、指定会话最近 N 轮对话。
     *
     * 一轮对话包含一条用户消息和一条助手回复。
     *
     * @param userId 用户 ID
     * @param conversationId 会话 ID
     * @param maxRounds 最大保留轮数
     * @return 最近 N 轮消息副本
     */
    public List<ModelMessage> getRecentMessages(
            String userId,
            String conversationId,
            int maxRounds) {

        // 参数校验
        if (maxRounds <= 0) {
            throw new IllegalArgumentException("最大对话轮数必须大于 0");
        }

        List<ModelMessage> messages = getMessages(userId, conversationId);

        // 每轮暂时按两条消息计算：User + Assistant
        int maxMessages = maxRounds * 2;

        if (messages.size() <= maxMessages) {
            return messages;
        }

        // 截取最近 N 轮消息
        return new ArrayList<>(
                messages.subList(messages.size() - maxMessages, messages.size())
        );
    }

    /**
     * 保存本轮新增消息到指定会话。
     *
     * @param userId 用户 ID
     * @param conversationId 会话 ID
     * @param newMessages 本轮新增消息
     */
    public void appendMessages(
            String userId,
            String conversationId,
            List<ModelMessage> newMessages) {

        ConcurrentHashMap<String, List<ModelMessage>> userMemory =
                memory.computeIfAbsent(
                        userId,
                        key -> new ConcurrentHashMap<>()
                );

        List<ModelMessage> history = userMemory.computeIfAbsent(
                conversationId,
                key -> new ArrayList<>()
        );

        synchronized (history) {
            history.addAll(newMessages);
        }
    }

    /**
     * 保存指定用户、指定会话的完整聊天记录。
     *
     * @param userId 用户 ID
     * @param conversationId 会话 ID
     * @param messages 完整聊天记录
     */
    public void saveMessages(String userId,
                             String conversationId,
                             List<ModelMessage> messages) {

        ConcurrentHashMap<String, List<ModelMessage>> userMemory =
                memory.computeIfAbsent(
                        userId,
                        key -> new ConcurrentHashMap<>()
                );

        List<ModelMessage> history = userMemory.computeIfAbsent(
                conversationId,
                key -> new ArrayList<>()
        );

        // 同步替换历史记录，避免并发读写冲突
        synchronized (history) {
            history.clear();
            history.addAll(messages);
        }
    }

    /**
     * 清除指定用户、指定会话的聊天记录。
     *
     * @param userId 用户 ID
     * @param conversationId 会话 ID
     */
    public void clear(String userId, String conversationId) {

        ConcurrentHashMap<String, List<ModelMessage>> userMemory =
                memory.get(userId);

        if (userMemory != null) {
            userMemory.remove(conversationId);
        }
    }

}
