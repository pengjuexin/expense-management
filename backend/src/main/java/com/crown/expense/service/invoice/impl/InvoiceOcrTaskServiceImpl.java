/**
 * 发票 OCR 识别任务实现：任务落库，后台定时批量查询并保存识别结果。
 */
package com.crown.expense.service.invoice.impl;



import java.util.stream.Collectors;
import com.crown.expense.common.Java8Compat;
import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.dao.invoice.InvoiceOcrTaskMapper;
import com.crown.expense.integration.invoice.InvoiceOcrGateway;
import com.crown.expense.service.invoice.InvoiceOcrTaskService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class InvoiceOcrTaskServiceImpl implements InvoiceOcrTaskService {
    private static final Logger log = LoggerFactory.getLogger(InvoiceOcrTaskServiceImpl.class);
    private static final int MAX_BATCH_SIZE = 50;
    private static final int POLL_DELAY_SECONDS = 3;
    private static final int ERROR_DELAY_SECONDS = 10;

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
        if (attachmentIds == null || attachmentIds.isEmpty()) return Java8Compat.listOf();
        List<JsonNode> results = new ArrayList<>();
        for (Map<String, Object> row : mapper.byAttachments(organizationId, attachmentIds)) {
            ObjectNode node = jsons.mapper().createObjectNode();
            node.put("attachmentId", string(row, "attachmentId"));
            node.put("status", publicStatus(string(row, "status")));
            node.put("message", string(row, "message"));
            node.put("retryAfterMs", number(row, "retryAfterMs"));
            node.set("items", parseItems(string(row, "resultJson")));
            results.add(node);
        }
        return results;
    }

    /**
     * 前端轮询触发查询：先用条件更新抢占任务，避免多标签页/多用户重复调用外部 OCR；
     * 未到 next_poll_at 的任务只返回状态，不再请求外部服务。
     */
    @Override
    public List<JsonNode> refresh(String organizationId, List<String> attachmentIds) {
        List<String> ids = normalizeAttachmentIds(attachmentIds);
        if (ids.isEmpty()) return Java8Compat.listOf();
        List<Map<String, Object>> claimed = new ArrayList<>();
        for (Map<String, Object> row : mapper.byAttachments(organizationId, ids)) {
            if (!"SUBMITTED".equalsIgnoreCase(string(row, "status"))) continue;
            String taskId = string(row, "ocrTaskId");
            if (Java8Compat.isBlank(taskId)) continue;
            if (mapper.claimForQuery(taskId, organizationId, POLL_DELAY_SECONDS) == 1) claimed.add(row);
        }
        if (!claimed.isEmpty()) queryClaimed(claimed);
        return results(organizationId, ids);
    }

    /** 批量调用外部 OCR，并回写结果；单次失败只影响本轮任务。 */
    private void queryClaimed(List<Map<String, Object>> claimed) {
        List<String> attachmentIds = claimed.stream()
                .map((row) -> string(row, "attachmentId"))
                .filter((attachmentId) -> !Java8Compat.isBlank(attachmentId))
                .distinct()
                .collect(Collectors.toList());
        if (attachmentIds.isEmpty()) return;
        Map<String, InvoiceOcrGateway.OcrResult> outcomes = new LinkedHashMap<>();
        String error = null;
        try {
            for (InvoiceOcrGateway.OcrResult outcome : gateway.query(attachmentIds)) {
                outcomes.put(outcome.attachmentId(), outcome);
            }
        } catch (RuntimeException exception) {
            error = truncate(exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage());
            log.warn("前端轮询触发 OCR 查询失败 attachmentIds={}", attachmentIds, exception);
        }
        for (Map<String, Object> row : claimed) {
            String taskId = string(row, "ocrTaskId");
            if (error != null) {
                mapper.markQueryError(taskId, error, ERROR_DELAY_SECONDS);
                continue;
            }
            InvoiceOcrGateway.OcrResult outcome = outcomes.get(string(row, "attachmentId"));
            if (outcome == null || !outcome.completed()) continue;
            String status = "FAILED".equalsIgnoreCase(outcome.status()) ? "FAILED" : "PASSED";
            List<JsonNode> items = outcome.items() == null ? Java8Compat.listOf() : outcome.items();
            String resultJson = items.isEmpty() ? null : jsons.write(items);
            mapper.complete(taskId, status, resultJson, truncate(outcome.message()));
        }
    }

    /** 去重、去空并限制单次批量大小，避免一次请求放大外部 OCR 调用。 */
    private List<String> normalizeAttachmentIds(List<String> attachmentIds) {
        if (attachmentIds == null) return Java8Compat.listOf();
        List<String> ids = attachmentIds.stream()
                .filter((id) -> id != null && !Java8Compat.isBlank(id))
                .map(String::trim)
                .distinct()
                .collect(Collectors.toList());
        if (ids.size() > MAX_BATCH_SIZE) {
            throw ApiException.badRequest("单次最多查询" + MAX_BATCH_SIZE + "张发票");
        }
        return ids;
    }

    /** 数据库状态对页面只暴露识别中、成功、失败三种。 */
    private String publicStatus(String status) {
        if ("PASSED".equalsIgnoreCase(status) || "FAILED".equalsIgnoreCase(status)) return status.toUpperCase();
        return "PENDING";
    }

    private ArrayNode parseItems(String resultJson) {
        if (resultJson == null || Java8Compat.isBlank(resultJson)) return jsons.mapper().createArrayNode();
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

    private long number(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return value instanceof Number ? Math.max(0L, ((Number) value).longValue()) : 0L;
    }

    private String truncate(String value) {
        if (value == null) return null;
        String text = value.trim();
        return text.length() <= 500 ? text : text.substring(0, 500);
    }
}
