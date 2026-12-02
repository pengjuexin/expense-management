/**
 * 携带业务错误信息的异常类型。
 */
package com.crown.expense.common;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {
    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    /** 查询数据；无输入参数。 */
    public HttpStatus getStatus() {
        return status;
    }

    /** 执行业务处理；关键参数：message。 */
    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, message);
    }

    /** 执行业务处理；关键参数：message。 */
    public static ApiException badRequest(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }

    /** 执行业务处理；关键参数：message。 */
    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, message);
    }
}
