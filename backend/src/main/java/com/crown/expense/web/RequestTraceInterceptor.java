/**
 * HTTP 通道拦截器：生成请求追踪 ID，并输出访问日志（进入、完成、耗时、状态码）。
 */
package com.crown.expense.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.UUID;

/** Adds a per-request correlation id at the HTTP channel boundary. */
@Component
public class RequestTraceInterceptor implements HandlerInterceptor {
    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    private static final Logger log = LoggerFactory.getLogger(RequestTraceInterceptor.class);
    private static final String MDC_KEY = "requestId";
    private static final String START_TIME_KEY = "requestStartTime";

    @Override
    /** 处理 HTTP 请求拦截生命周期；关键参数：request、response、handler。 */
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String requestId = UUID.randomUUID().toString();
        MDC.put(MDC_KEY, requestId);
        response.setHeader(REQUEST_ID_HEADER, requestId);
        request.setAttribute(START_TIME_KEY, System.currentTimeMillis());
        log.info("HTTP 请求进入 {} {} requestId={}", request.getMethod(), request.getRequestURI(), requestId);
        return true;
    }

    @Override
    /** 处理 HTTP 请求拦截生命周期；关键参数：request、response、handler、exception。 */
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception exception) {
        try {
            Object started = request.getAttribute(START_TIME_KEY);
            long costMillis = started instanceof Long startTime ? System.currentTimeMillis() - startTime : -1;
            int status = response.getStatus();
            String summary = request.getMethod() + " " + request.getRequestURI() + " -> " + status + " (" + costMillis + "ms) requestId=" + MDC.get(MDC_KEY);
            if (exception != null || status >= 500) {
                log.error("HTTP 请求失败 {}", summary, exception);
            } else if (status >= 400) {
                log.warn("HTTP 请求异常 {}", summary);
            } else {
                log.info("HTTP 请求完成 {}", summary);
            }
        } finally {
            MDC.remove(MDC_KEY);
        }
    }
}
