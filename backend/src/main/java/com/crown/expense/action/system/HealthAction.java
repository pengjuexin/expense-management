/**
 * 后端健康检查 HTTP 接口。
 */
package com.crown.expense.action.system;


import com.crown.expense.common.Java8Compat;
import com.crown.expense.common.ApiEnvelope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthAction {
    @GetMapping("/health")
    /** 检查服务健康状态；无输入参数。 */
    public ApiEnvelope<Map<String, String>> health() { return ApiEnvelope.ok(Java8Compat.mapOf("status", "UP")); }
}
