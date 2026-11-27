package com.crown.expense.web;

import com.crown.expense.common.ApiEnvelope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {
    @GetMapping("/health")
    public ApiEnvelope<Map<String, String>> health() { return ApiEnvelope.ok(Map.of("status", "UP")); }
}
