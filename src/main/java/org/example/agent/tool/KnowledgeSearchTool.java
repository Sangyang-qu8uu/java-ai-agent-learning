
package org.example.agent.tool;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.annotation.Resource;
import org.example.agent.api.RetrieverService;
import org.example.agent.api.ToolService;
import org.example.agent.model.ToolDefinition;
import org.example.agent.model.UserContext;
import org.example.agent.rag.retrieval.RetrievalRequest;
import org.example.agent.rag.retrieval.RetrievalResult;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 知识库检索工具
 * @since 2026/12/18
 */
@Component
public class KnowledgeSearchTool implements ToolService {

    @Resource
    private RetrieverService retrieverService;

    /**
     * 定义知识库检索工具，供 LLM 判断是否调用
     */
    @Override
    public ToolDefinition getDefinition() {
        Map<String, Object> parameters = Map.of(
                "type", "object",
                "properties", Map.of(
                        "query", Map.of(
                                "type", "string",
                                "description", "需要从知识库检索的具体问题"
                        )
                ),
                "required", List.of("query"),
                "additionalProperties", false
        );

        return new ToolDefinition(
                "knowledgeSearch",
                "当用户询问 Java AI Agent、RAG、项目技术实现或知识库中的相关技术知识时，调用此工具检索知识库资料。普通闲聊不需要调用。",
                parameters
        );
    }

    /**
     * 执行知识库检索
     */
    @Override
    public String execute(JsonNode arguments, UserContext userContext) {
        // 获取模型生成的检索问题
        String query = arguments.get("query").asText();

        // 构建检索请求
        RetrievalRequest request = new RetrievalRequest();
        request.setQuery(query);

        // 执行向量检索
        List<RetrievalResult> results = retrieverService.retrieve(request);

        // 没有检索结果时返回提示
        if (results.isEmpty()) {
            return "知识库中没有检索到相关资料。";
        }

        // 将检索结果转换为上下文，返回给 LLM
        return retrieverService.buildContext(results);
    }
}
