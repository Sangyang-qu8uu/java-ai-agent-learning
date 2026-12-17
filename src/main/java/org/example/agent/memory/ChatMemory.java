
package org.example.agent.memory;

import org.example.agent.model.ModelMessage;
import org.springframework.stereotype.Component;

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
@Component
public class ChatMemory {

    /**
     * 第一层 Key：用户 ID
     * 第二层 Key：会话 ID
     * Value：当前会话的聊天记录
     */
    private final ConcurrentHashMap<String, ConcurrentHashMap<String, List<ModelMessage>>> memory =
            new ConcurrentHashMap<>();

    /**
     * 一轮完整的 Agent 对话。
     */
    private static class ConversationRound {

        private final List<ModelMessage> messages = new ArrayList<>();

        // 标记本轮是否已经收到 Assistant 最终回答
        private boolean completed;
    }

    /**
     * 获取指定用户、指定会话的历史消息。
     *
     * @param userId         用户 ID
     * @param conversationId 会话 ID
     * @return 历史消息副本
     */
    public List<ModelMessage> getMessages(
            String userId,
            String conversationId) {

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
     * 获取指定用户、指定会话最近 N 个完整轮次，以及未完成的轮次。
     *
     * @param userId         用户 ID
     * @param conversationId 会话 ID
     * @param maxRounds      最大保留轮数
     * @return 最近轮次的消息副本
     */
    public List<ModelMessage> getRecentMessages(
            String userId,
            String conversationId,
            int maxRounds) {

        if (maxRounds <= 0) {
            throw new IllegalArgumentException("最大对话轮数必须大于 0");
        }

        List<ModelMessage> messages = getMessages(userId, conversationId);

        List<ConversationRound> rounds = splitIntoRounds(messages);

        int completedCount = 0;

        // 统计完整对话轮数
        for (ConversationRound round : rounds) {
            if (round.completed) {
                completedCount++;
            }
        }

        // 完整轮数没有超过限制，直接返回全部历史
        if (completedCount <= maxRounds) {
            return messages;
        }

        // 从后往前找到最近 N 个完整轮次的起始位置
        int remaining = maxRounds;
        int startIndex = rounds.size() - 1;

        for (int i = rounds.size() - 1; i >= 0; i--) {
            if (rounds.get(i).completed) {
                remaining--;

                if (remaining == 0) {
                    startIndex = i;
                    break;
                }
            }
        }

        // 如果更早的位置存在未完成轮次，也必须保留
        for (int i = 0; i < startIndex; i++) {
            if (!rounds.get(i).completed) {
                startIndex = i;
                break;
            }
        }

        // 将需要保留的轮次重新展开成消息列表
        return flattenRounds(rounds.subList(startIndex, rounds.size()));
    }

    /**
     * 获取指定会话中需要生成摘要的完整旧消息。
     * <p>
     * 只返回历史开头连续的完整轮次，遇到未完成轮次立即停止。
     *
     * @param userId         用户 ID
     * @param conversationId 会话 ID
     * @param maxRounds      最近需要保留的轮数
     * @return 需要生成摘要的旧消息
     */
    public List<ModelMessage> getOldMessages(
            String userId,
            String conversationId,
            int maxRounds) {

        if (maxRounds <= 0) {
            throw new IllegalArgumentException("最大对话轮数必须大于 0");
        }

        List<ModelMessage> messages = getMessages(userId, conversationId);

        List<ConversationRound> rounds = splitIntoRounds(messages);

        int completedCount = 0;

        for (ConversationRound round : rounds) {
            if (round.completed) {
                completedCount++;
            }
        }

        // 完整轮数没有超过保留限制，不需要生成摘要
        if (completedCount <= maxRounds) {
            return new ArrayList<>();
        }

        // 找到最近 N 个完整轮次的起始位置
        int remaining = maxRounds;
        int cutoffIndex = rounds.size() - 1;

        for (int i = rounds.size() - 1; i >= 0; i--) {
            if (rounds.get(i).completed) {
                remaining--;

                if (remaining == 0) {
                    cutoffIndex = i;
                    break;
                }
            }
        }

        List<ModelMessage> oldMessages = new ArrayList<>();

        // 只提取连续的完整旧轮次
        for (int i = 0; i < cutoffIndex; i++) {
            ConversationRound round = rounds.get(i);

            // 遇到未完成轮次，停止裁剪，保证旧消息是连续前缀
            if (!round.completed) {
                break;
            }

            oldMessages.addAll(round.messages);
        }

        return oldMessages;
    }

    /**
     * 将历史消息按照完整 Agent 对话轮次进行分组。
     * <p>
     * User 消息开始一轮对话。
     * Assistant 带 ToolCall 时，当前轮次继续。
     * Tool 消息不结束轮次。
     * Assistant 不带 ToolCall 时，当前轮次结束。
     *
     * @param messages 历史消息
     * @return 分组后的对话轮次
     */
    private List<ConversationRound> splitIntoRounds(
            List<ModelMessage> messages) {

        List<ConversationRound> rounds = new ArrayList<>();

        ConversationRound currentRound = null;

        for (ModelMessage message : messages) {

            // User 消息表示新一轮对话开始
            if ("user".equals(message.getRole())) {

                // 上一轮尚未完成时，也先保留下来
                if (currentRound != null) {
                    rounds.add(currentRound);
                }

                currentRound = new ConversationRound();
            }

            // 没有 User 消息却出现其他消息，作为未完成消息保留
            if (currentRound == null) {
                currentRound = new ConversationRound();
            }

            currentRound.messages.add(message);

            // Assistant 不带 ToolCall，表示本轮最终回答完成
            if (isFinalAssistantMessage(message)) {
                currentRound.completed = true;
                rounds.add(currentRound);

                // 当前轮次已经结束，等待下一条 User 消息
                currentRound = null;
            }
        }

        // 保存最后一个尚未完成的轮次
        if (currentRound != null) {
            rounds.add(currentRound);
        }

        return rounds;
    }

    /**
     * 判断是否为 Assistant 最终回答。
     *
     * @param message 对话消息
     * @return true 表示本轮对话已经结束
     */
    private boolean isFinalAssistantMessage(ModelMessage message) {

        return "assistant".equals(message.getRole())
                && (message.getToolCalls() == null
                || message.getToolCalls().isEmpty());
    }

    /**
     * 将多个对话轮次重新展开为消息列表。
     *
     * @param rounds 对话轮次
     * @return 展开后的消息列表
     */
    private List<ModelMessage> flattenRounds(
            List<ConversationRound> rounds) {

        List<ModelMessage> result = new ArrayList<>();

        for (ConversationRound round : rounds) {
            result.addAll(round.messages);
        }

        return result;
    }

    /**
     * 保存本轮新增消息到指定会话。
     *
     * @param userId         用户 ID
     * @param conversationId 会话 ID
     * @param newMessages    本轮新增消息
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
     * @param userId         用户 ID
     * @param conversationId 会话 ID
     * @param messages       完整聊天记录
     */
    public void saveMessages(
            String userId,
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

        synchronized (history) {
            history.clear();
            history.addAll(messages);
        }
    }

    /**
     * 清除指定用户、指定会话的聊天记录。
     *
     * @param userId         用户 ID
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
