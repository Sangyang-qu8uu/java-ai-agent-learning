
package org.example.agent.core;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.example.agent.model.ModelClient;
import org.example.agent.model.ModelMessage;
import org.example.agent.model.UserContext;

import java.util.List;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description Agent 单次请求执行上下文
 * @since 2026/12/17
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class AgentContext {

    /**
     * 当前请求使用的模型客户端
     */
    public ModelClient modelClient;

    public List<ModelMessage> messages;
    public String message;

    public String summary;

    public UserContext userContext;




}
