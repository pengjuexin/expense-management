/**
 * 统一 API 成功响应格式。
 */
package com.crown.expense.common;

public record ApiEnvelope<T>(boolean success, T data, String message) {
    /** 执行业务处理；关键参数：data。 */
    public static <T> ApiEnvelope<T> ok(T data) {
        return new ApiEnvelope<>(true, data, null);
    }

    /** 执行业务处理；关键参数：message。 */
    public static ApiEnvelope<Void> error(String message) {
        return new ApiEnvelope<>(false, null, message);
    }
}
