/**
 * 发票明细业务实现：保存发票与申请单关联、维护查验结果并执行提交前校验。
 */
package com.crown.expense.service.invoice.impl;



import java.util.stream.Collectors;
import com.crown.expense.common.Java8Compat;
import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.dao.invoice.InvoiceDetailMapper;
import com.crown.expense.service.invoice.InvoiceDetailService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class InvoiceDetailServiceImpl implements InvoiceDetailService {
    private static final int MESSAGE_MAX_LENGTH = 500;

    private final InvoiceDetailMapper mapper;
    private final Jsons jsons;

    public InvoiceDetailServiceImpl(InvoiceDetailMapper mapper, Jsons jsons) {
        this.mapper = mapper;
        this.jsons = jsons;
    }

    @Override
    public List<InvoiceDetail> byDocument(String organizationId, String type, String documentId) {
        return mapper.byDocument(organizationId, type, documentId).stream().map(this::detail).collect(Collectors.toList());
    }

    @Override
    public List<JsonNode> detailsJson(String organizationId, String type, String documentId) {
        return byDocument(organizationId, type, documentId).stream().map(this::json).collect(Collectors.toList());
    }

    @Override
    public InvoiceDetail findByDocumentAndInvoiceNo(String organizationId, String type, String documentId, String invoiceNo) {
        if (documentId == null || Java8Compat.isBlank(documentId) || invoiceNo == null || Java8Compat.isBlank(invoiceNo)) return null;
        Map<String, Object> row = mapper.findByDocumentAndInvoiceNo(organizationId, type, documentId,
                InvoiceDetailService.normalizeInvoiceNo(invoiceNo));
        return row == null ? null : detail(row);
    }

    @Override
    public InvoiceDetail findPassedByInvoiceNo(String organizationId, String invoiceNo, String documentId) {
        if (invoiceNo == null || Java8Compat.isBlank(invoiceNo)) return null;
        Map<String, Object> row = mapper.passedByInvoiceNo(organizationId,
                InvoiceDetailService.normalizeInvoiceNo(invoiceNo), documentId);
        return row == null ? null : detail(row);
    }

    @Transactional
    @Override
    public void upsertVerification(String organizationId, String type, String documentId,
                                   InvoiceRow row, String verifyStatus, String verifyMessage) {
        mapper.upsert(UUID.randomUUID().toString(), organizationId, type, documentId,
                row.invoiceType(), row.invoiceCode(), InvoiceDetailService.normalizeInvoiceNo(row.invoiceNo()),
                row.taxRate(), blankToNull(row.invoiceDate()),
                row.amount(), row.taxAmount(), row.netAmount(), row.checkCode(),
                verifyStatus, truncate(verifyMessage));
    }

    @Transactional
    @Override
    public void syncAfterSave(String organizationId, String type, String documentId, JsonNode invoiceRows) {
        if (invoiceRows == null || !invoiceRows.isArray()) {
            deleteByDocument(organizationId, type, documentId);
            return;
        }
        Map<String, InvoiceRow> current = currentRows(invoiceRows);
        List<InvoiceDetail> existing = byDocument(organizationId, type, documentId);
        Set<String> currentNos = current.keySet();
        Map<String, InvoiceDetail> existingByNo = new LinkedHashMap<>();
        List<String> deletedIds = new ArrayList<>();
        List<Map<String, Object>> pendingRows = new ArrayList<>();
        for (InvoiceDetail detail : existing) {
            String invoiceNo = InvoiceDetailService.normalizeInvoiceNo(detail.invoiceNo());
            existingByNo.put(invoiceNo, detail);
            if (!currentNos.contains(invoiceNo)) {
                deletedIds.add(detail.invoiceDetailId());
            }
        }
        if (!deletedIds.isEmpty()) mapper.deleteByIds(deletedIds);
        for (Map.Entry<String, InvoiceRow> entry : current.entrySet()) {
            InvoiceDetail detail = existingByNo.get(entry.getKey());
            if (detail == null) {
                // 新建单据或新增发票行：先登记关联，查验结果等待查验接口回填。
                pendingRows.add(verificationRow(organizationId, type, documentId, entry.getValue(), "PENDING", null));
            } else if (!InvoiceDetailService.sameInvoice(detail, entry.getValue())) {
                // 发票关键信息发生变化，旧查验结果失效，提交前必须重新查验。
                pendingRows.add(verificationRow(organizationId, type, documentId, entry.getValue(), "PENDING", null));
            }
        }
        for (int start = 0; start < pendingRows.size(); start += 250) {
            mapper.upsertBatch(pendingRows.subList(start, Math.min(start + 250, pendingRows.size())));
        }
    }

    @Transactional
    @Override
    public void deleteByDocument(String organizationId, String type, String documentId) {
        mapper.deleteByDocument(organizationId, type, documentId);
    }

    @Override
    public String activeWorkflowConflict(String organizationId, String invoiceNo, String documentId) {
        String normalized = InvoiceDetailService.normalizeInvoiceNo(invoiceNo);
        if (Java8Compat.isBlank(normalized)) return null;
        Map<String, Object> owner = mapper.activeWorkflowByInvoiceNo(organizationId, normalized, documentId);
        if (owner == null) return null;
        String documentNo = string(owner, "documentNo", "document_no");
        String status = string(owner, "status", "status");
        String statusLabel = "PENDING_APPROVAL".equalsIgnoreCase(status) ? "正在审批" : "审批完成";
        return "发票号码“" + normalized + "”已在" + statusLabel + "的单据"
                + (Java8Compat.isBlank(documentNo) ? "" : "“" + documentNo + "”") + "中使用，不能重复提交";
    }

    @Override
    public void assertInvoiceNumbersAvailable(String organizationId, String documentId, JsonNode invoiceRows) {
        if (invoiceRows == null || !invoiceRows.isArray()) return;
        Set<String> seen = new LinkedHashSet<>();
        for (JsonNode node : invoiceRows) {
            String invoiceNo = InvoiceDetailService.row(node).invoiceNo();
            if (Java8Compat.isBlank(invoiceNo)) continue;
            if (!seen.add(invoiceNo)) throw ApiException.badRequest("单据内发票号码重复：" + invoiceNo);
            String conflict = activeWorkflowConflict(organizationId, invoiceNo, documentId);
            if (conflict != null) throw ApiException.conflict(conflict);
        }
    }

    @Override
    public void assertVerified(String organizationId, String type, String documentId, JsonNode invoiceRows) {
        if (invoiceRows == null || !invoiceRows.isArray()) {
            throw ApiException.conflict("请至少添加一条发票明细并完成查验");
        }
        assertInvoiceNumbersAvailable(organizationId, documentId, invoiceRows);
        List<InvoiceRow> rows = new ArrayList<>();
        for (JsonNode node : invoiceRows) {
            InvoiceRow row = InvoiceDetailService.row(node);
            if (!row.empty()) rows.add(row);
        }
        if (rows.isEmpty()) throw ApiException.conflict("请至少添加一条发票明细并完成查验");
        Map<String, InvoiceDetail> details = new LinkedHashMap<>();
        for (InvoiceDetail detail : byDocument(organizationId, type, documentId)) {
            details.put(InvoiceDetailService.normalizeInvoiceNo(detail.invoiceNo()), detail);
        }
        Set<String> seen = new LinkedHashSet<>();
        for (InvoiceRow row : rows) {
            String invoiceNo = InvoiceDetailService.normalizeInvoiceNo(row.invoiceNo());
            if (Java8Compat.isBlank(invoiceNo)) throw ApiException.conflict("请补全发票号码");
            if (!seen.add(invoiceNo)) throw ApiException.conflict("单据内发票号码重复：" + invoiceNo);
            InvoiceDetail detail = details.get(invoiceNo);
            if (detail == null) throw ApiException.conflict("发票尚未查验，不能提交审核：" + invoiceNo);
            if ("PENDING".equals(detail.verifyStatus())) {
                throw ApiException.conflict("发票尚未查验或信息已变更，请重新查验：" + invoiceNo);
            }
            if (!detail.passed()) {
                String reason = detail.verifyMessage() == null || Java8Compat.isBlank(detail.verifyMessage())
                        ? "" : "（" + detail.verifyMessage() + "）";
                throw ApiException.conflict("发票查验未通过，不能提交审核：" + invoiceNo + reason);
            }
            if (!InvoiceDetailService.sameInvoice(detail, row)) {
                throw ApiException.conflict("发票信息已变更，请重新查验：" + invoiceNo);
            }
        }
        String other = mapper.findOtherPassedInvoice(organizationId, documentId, new ArrayList<>(seen));
        if (other != null) {
            throw ApiException.conflict("发票已被其他单据查验通过，不能重复使用：" + other);
        }
    }

    private Map<String, InvoiceRow> currentRows(JsonNode invoiceRows) {
        Map<String, InvoiceRow> result = new LinkedHashMap<>();
        for (JsonNode node : invoiceRows) {
            InvoiceRow row = InvoiceDetailService.row(node);
            if (row.empty()) continue;
            String invoiceNo = InvoiceDetailService.normalizeInvoiceNo(row.invoiceNo());
            if (!Java8Compat.isBlank(invoiceNo)) result.put(invoiceNo, row);
        }
        return result;
    }

    private Map<String, Object> verificationRow(String organizationId, String type, String documentId,
                                                InvoiceRow row, String verifyStatus, String verifyMessage) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("invoiceDetailId", UUID.randomUUID().toString());
        values.put("organizationId", organizationId);
        values.put("type", type);
        values.put("documentId", documentId);
        values.put("invoiceType", row.invoiceType());
        values.put("invoiceCode", row.invoiceCode());
        values.put("invoiceNo", InvoiceDetailService.normalizeInvoiceNo(row.invoiceNo()));
        values.put("taxRate", row.taxRate());
        values.put("invoiceDate", blankToNull(row.invoiceDate()));
        values.put("amount", row.amount());
        values.put("taxAmount", row.taxAmount());
        values.put("netAmount", row.netAmount());
        values.put("checkCode", row.checkCode());
        values.put("verifyStatus", verifyStatus);
        values.put("verifyMessage", truncate(verifyMessage));
        return values;
    }

    private InvoiceDetail detail(Map<String, Object> row) {
        return new InvoiceDetail(
                string(row, "invoiceDetailId", "invoice_detail_id"),
                string(row, "invoiceType", "invoice_type"),
                string(row, "invoiceCode", "invoice_code"),
                string(row, "invoiceNo", "invoice_no"),
                string(row, "taxRate", "tax_rate"),
                string(row, "invoiceDate", "invoice_date"),
                decimal(row, "amount"),
                decimal(row, "taxAmount", "tax_amount"),
                decimal(row, "netAmount", "net_amount"),
                string(row, "checkCode", "check_code"),
                string(row, "verifyStatus", "verify_status"),
                string(row, "verifyMessage", "verify_message"),
                string(row, "verifiedAt", "verified_at"));
    }

    private JsonNode json(InvoiceDetail detail) {
        ObjectNode node = jsons.mapper().createObjectNode();
        node.put("invoiceDetailId", detail.invoiceDetailId());
        node.put("invoiceType", detail.invoiceType());
        node.put("invoiceCode", detail.invoiceCode());
        node.put("invoiceNo", detail.invoiceNo());
        node.put("taxRate", detail.taxRate());
        node.put("invoiceDate", detail.invoiceDate());
        if (detail.amount() != null) node.put("amount", detail.amount()); else node.putNull("amount");
        if (detail.taxAmount() != null) node.put("taxAmount", detail.taxAmount()); else node.putNull("taxAmount");
        if (detail.netAmount() != null) node.put("netAmount", detail.netAmount()); else node.putNull("netAmount");
        node.put("checkCode", detail.checkCode());
        node.put("verifyStatus", detail.verifyStatus());
        node.put("verifyMessage", detail.verifyMessage());
        node.put("verifiedAt", detail.verifiedAt());
        return node;
    }

    private String string(Map<String, Object> row, String camel, String snake) {
        Object value = row.get(camel);
        if (value == null && !row.containsKey(camel)) value = row.get(snake);
        return value == null ? "" : value.toString();
    }

    private BigDecimal decimal(Map<String, Object> row, String... keys) {
        for (String key : keys) {
            Object value = row.get(key);
            if (value == null) continue;
            if (value instanceof BigDecimal) return (BigDecimal) value;
            if (value instanceof Number) return new BigDecimal(value.toString());
            String text = value.toString().replace(",", "").trim();
            if (Java8Compat.isBlank(text)) continue;
            try {
                return new BigDecimal(text);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private String blankToNull(String value) { return value == null || Java8Compat.isBlank(value) ? null : value; }

    private String truncate(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.length() <= MESSAGE_MAX_LENGTH ? trimmed : trimmed.substring(0, MESSAGE_MAX_LENGTH);
    }
}
