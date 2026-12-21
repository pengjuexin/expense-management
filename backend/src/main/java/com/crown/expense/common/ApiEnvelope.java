/**
 * 统一 API 成功响应格式。
 */
package com.crown.expense.common;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.ANY)
public final class ApiEnvelope<T> {
    @JsonProperty("success")
    private final boolean success;
    @JsonProperty("data")
    private final T data;
    @JsonProperty("message")
    private final String message;

    public ApiEnvelope(boolean success, T data, String message) {
        this.success = success;
        this.data = data;
        this.message = message;
    }

    /** 执行业务处理；关键参数：data。 */
    public static <T> ApiEnvelope<T> ok(T data) {
        return new ApiEnvelope<T>(true, data, null);
    }

    /** 执行业务处理；关键参数：message。 */
    public static ApiEnvelope<Void> error(String message) {
        return new ApiEnvelope<Void>(false, null, message);
    }

    public boolean success() { return success; }

    public T data() { return data; }

    public String message() { return message; }
}
