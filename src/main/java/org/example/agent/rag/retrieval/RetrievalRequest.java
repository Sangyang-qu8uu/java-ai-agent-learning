package org.example.agent.rag.retrieval;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 检索请求体
 * @since 2026/12/16
 */
@Setter
@Getter
public class RetrievalRequest {

    /**
     * 用户问题
     */
    private String query;

    /**
     * top-k|检索结果中，选出相似度最高的 K 条记录
     */
    private Integer topK;

}
