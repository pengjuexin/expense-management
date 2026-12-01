/**
 * HTTP 请求入口：接收并校验请求参数，委托流程层处理后返回结果。
 */
package com.crown.expense.action.system;

import com.crown.expense.common.ApiEnvelope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {
    @GetMapping("/health")
    /** 检查服务健康状态；无输入参数。 */
    public ApiEnvelope<Map<String, String>> health() { return ApiEnvelope.ok(Map.of("status", "UP")); }
}
