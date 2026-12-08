/**
 * 发票 OCR 识别任务实现：任务落库，后台定时批量查询并保存识别结果。
 */
package com.crown.expense.service.invoice.impl;

import com.crown.expense.common.Jsons;
import com.crown.expense.dao.invoice.InvoiceOcrTaskMapper;
import com.crown.expense.integration.invoice.InvoiceOcrGateway;
import com.crown.expense.service.invoice.InvoiceOcrTaskService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class InvoiceOcrTaskServiceImpl implements InvoiceOcrTaskService {
    private static final int BATCH_SIZE = 200;

    private final InvoiceOcrTaskMapper mapper;
    private final InvoiceOcrGateway gateway;
    private final Jsons jsons;

    public InvoiceOcrTaskServiceImpl(InvoiceOcrTaskMapper mapper, InvoiceOcrGateway gateway, Jsons jsons) {
        this.mapper = mapper;
        this.gateway = gateway;
        this.jsons = jsons;
    }

    @Transactional
    @Override
    public void submit(String organizationId, String attachmentId) {
        mapper.upsertSubmitted(UUID.randomUUID().toString(), organizationId, attachmentId);
    }

    @Override
    public List<JsonNode> results(String organizationId, List<String> attachmentIds) {
        if (attachmentIds == null || attachmentIds.isEmpty()) return List.of();
        List<JsonNode> results = new ArrayList<>();
        for (Map<String, Object> row : mapper.byAttachments(organizationId, attachmentIds)) {
            ObjectNode node = jsons.mapper().createObjectNode();
            node.put("attachmentId", string(row, "attachmentId"));
            node.put("status", publicStatus(string(row, "status")));
            node.put("message", string(row, "message"));
            node.set("items", parseItems(string(row, "resultJson")));
            results.add(node);
        }
        return results;
    }

    @Transactional
    @Override
    public int pollPending() {
        List<Map<String, Object>> pending = mapper.pendingTasks(BATCH_SIZE);
        if (pending.isEmpty()) return 0;
        List<String> attachmentIds = pending.stream()
                .map((row) -> string(row, "attachmentId"))
                .filter((attachmentId) -> !attachmentId.isBlank())
                .distinct()
                .toList();
        if (attachmentIds.isEmpty()) return 0;
        Map<String, InvoiceOcrGateway.OcrResult> outcomes = new LinkedHashMap<>();
        for (InvoiceOcrGateway.OcrResult outcome : gateway.query(attachmentIds)) {
            outcomes.put(outcome.attachmentId(), outcome);
        }
        int completed = 0;
        for (Map<String, Object> row : pending) {
            String taskId = string(row, "ocrTaskId");
            InvoiceOcrGateway.OcrResult outcome = outcomes.get(string(row, "attachmentId"));
            if (outcome == null || !outcome.completed()) {
                mapper.markQueried(taskId);
                continue;
            }
            String status = "FAILED".equalsIgnoreCase(outcome.status()) ? "FAILED" : "PASSED";
            List<JsonNode> items = outcome.items() == null ? List.of() : outcome.items();
            String resultJson = items.isEmpty() ? null : jsons.write(items);
            mapper.complete(taskId, status, resultJson, truncate(outcome.message()));
            completed++;
        }
        return completed;
    }

    /** 数据库状态对页面只暴露识别中、成功、失败三种。 */
    private String publicStatus(String status) {
        if ("PASSED".equalsIgnoreCase(status) || "FAILED".equalsIgnoreCase(status)) return status.toUpperCase();
        return "PENDING";
    }

    private ArrayNode parseItems(String resultJson) {
        if (resultJson == null || resultJson.isBlank()) return jsons.mapper().createArrayNode();
        try {
            JsonNode items = jsons.parse(resultJson);
            return items.isArray() ? (ArrayNode) items : jsons.mapper().createArrayNode();
        } catch (RuntimeException exception) {
            return jsons.mapper().createArrayNode();
        }
    }

    private String string(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return value == null ? "" : value.toString();
    }

    private String truncate(String value) {
        if (value == null) return null;
        String text = value.trim();
        return text.length() <= 500 ? text : text.substring(0, 500);
    }
}
