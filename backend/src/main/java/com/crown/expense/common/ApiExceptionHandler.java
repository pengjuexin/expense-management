/**
 * 项目源码模块：实现文件名所示的页面、组件或基础功能。
 */
package com.crown.expense.common;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(ApiException.class)
    /** 执行业务处理；关键参数：exception。 */
    public ResponseEntity<ApiEnvelope<Void>> handleApi(ApiException exception) {
        return ResponseEntity.status(exception.getStatus()).body(ApiEnvelope.error(exception.getMessage()));
    }

    @ExceptionHandler({BindException.class, IllegalArgumentException.class})
    /** 执行业务处理；关键参数：exception。 */
    public ResponseEntity<ApiEnvelope<Void>> handleBadRequest(Exception exception) {
        return ResponseEntity.badRequest().body(ApiEnvelope.error(exception.getMessage()));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    /** 执行业务处理；关键参数：exception。 */
    public ResponseEntity<ApiEnvelope<Void>> handleDuplicate(DuplicateKeyException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiEnvelope.error("编码或单据号已存在"));
    }

    @ExceptionHandler(Exception.class)
    /** 执行业务处理；关键参数：exception。 */
    public ResponseEntity<ApiEnvelope<Void>> handleUnexpected(Exception exception) {
        return ResponseEntity.internalServerError().body(ApiEnvelope.error("服务器处理失败"));
    }
}
