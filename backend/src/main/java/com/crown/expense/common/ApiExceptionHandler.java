/**
 * 将后端异常转换为统一 API 错误响应。
 */
package com.crown.expense.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.NoHandlerFoundException;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    /** 执行业务处理；关键参数：exception。 */
    public ResponseEntity<ApiEnvelope<Void>> handleApi(ApiException exception) {
        log.warn("业务异常 {}: {}", exception.getStatus(), exception.getMessage());
        return ResponseEntity.status(exception.getStatus()).body(ApiEnvelope.error(exception.getMessage()));
    }

    @ExceptionHandler({BindException.class, IllegalArgumentException.class})
    /** 执行业务处理；关键参数：exception。 */
    public ResponseEntity<ApiEnvelope<Void>> handleBadRequest(Exception exception) {
        log.warn("参数校验失败: {}", exception.getMessage());
        return ResponseEntity.badRequest().body(ApiEnvelope.error(exception.getMessage()));
    }

    @ExceptionHandler(DuplicateKeyException.class)
    /** 执行业务处理；关键参数：exception。 */
    public ResponseEntity<ApiEnvelope<Void>> handleDuplicate(DuplicateKeyException exception) {
        log.warn("唯一键冲突: {}", exception.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiEnvelope.error("编码或单据号已存在"));
    }

    @ExceptionHandler(NoHandlerFoundException.class)
    /** 未匹配到任何接口时返回 404，而不是落到通用 500。 */
    public ResponseEntity<ApiEnvelope<Void>> handleNotFound(NoHandlerFoundException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiEnvelope.error("接口不存在"));
    }

    @ExceptionHandler(Exception.class)
    /** 执行业务处理；关键参数：exception。 */
    public ResponseEntity<ApiEnvelope<Void>> handleUnexpected(Exception exception) {
        log.error("服务器处理失败", exception);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ApiEnvelope.error("服务器处理失败"));
    }
}
