/**
 * 项目源码模块：实现文件名所示的页面、组件或基础功能。
 */
package com.crown.expense.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.UUID;

/** Adds a per-request correlation id at the HTTP channel boundary. */
@Component
public class RequestTraceInterceptor implements HandlerInterceptor {
    public static final String REQUEST_ID_HEADER = "X-Request-Id";
    private static final String MDC_KEY = "requestId";

    @Override
    /** 处理 HTTP 请求拦截生命周期；关键参数：request、response、handler。 */
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String requestId = UUID.randomUUID().toString();
        MDC.put(MDC_KEY, requestId);
        response.setHeader(REQUEST_ID_HEADER, requestId);
        return true;
    }

    @Override
    /** 处理 HTTP 请求拦截生命周期；关键参数：request、response、handler、exception。 */
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception exception) {
        MDC.remove(MDC_KEY);
    }
}
