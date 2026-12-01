/**
 * 项目源码模块：实现文件名所示的页面、组件或基础功能。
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
