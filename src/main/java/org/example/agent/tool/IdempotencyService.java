
package org.example.agent.tool;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Copyright (c) 2025 Your Company, Inc. All rights reserved.
 *
 * @author sang
 * @version 1.0
 * @description 工具幂等性管理服务
 * @since 2026/12/10
 */
public class IdempotencyService {

    // 保存幂等键和对应的执行结果。
    private final Map<String, String> results = new ConcurrentHashMap<>();

    /**
     * 查询指定幂等键是否已经执行。
     *
     * @param idempotencyKey 幂等键
     * @return 已保存的执行结果，未执行则返回 null
     */
    public String getResult(String idempotencyKey) {
        return results.get(idempotencyKey);
    }

    /**
     * 保存请求执行结果。
     *
     * @param idempotencyKey 幂等键
     * @param result 执行结果
     */
    public void saveResult(String idempotencyKey, String result) {

        validateKey(idempotencyKey);

        if (result == null) {
            throw new IllegalArgumentException("执行结果不能为空");
        }

        results.putIfAbsent(idempotencyKey, result);
    }

    /**
     * 使用相同幂等键时，只执行一次业务操作。
     *
     * @param idempotencyKey 幂等键
     * @param operation 需要执行的业务操作
     * @return 首次执行结果或之前保存的结果
     */
    public String executeOnce(String idempotencyKey, Supplier<String> operation) {

        validateKey(idempotencyKey);

        if (operation == null) {
            throw new IllegalArgumentException("业务操作不能为空");
        }

        return results.computeIfAbsent(idempotencyKey, key -> {
            // 只有当前 key 尚未保存结果时，才执行实际业务。
            return operation.get();
        });
    }

    /**
     * 校验幂等键。
     */
    private void validateKey(String idempotencyKey) {

        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new IllegalArgumentException("幂等键不能为空");
        }
    }
}
