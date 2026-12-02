/**
 * 注册 Web 拦截器等 HTTP 组件。
 */
package com.crown.expense.web;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class HttpChannelConfiguration implements WebMvcConfigurer {
    private final RequestTraceInterceptor requestTraceInterceptor;

    public HttpChannelConfiguration(RequestTraceInterceptor requestTraceInterceptor) {
        this.requestTraceInterceptor = requestTraceInterceptor;
    }

    @Override
    /** 创建或保存数据；关键参数：registry。 */
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(requestTraceInterceptor).addPathPatterns("/api/**");
    }
}
