/**
 * 业务服务实现：执行业务规则，并通过 Mapper 或集成接口访问数据。
 */
package com.crown.expense.service.finance.impl;

import com.crown.expense.dao.finance.FinanceMapper;
import com.crown.expense.integration.finance.U9VoucherGateway;
import com.crown.expense.common.ApiException;
import com.crown.expense.common.PageResult;
import com.crown.expense.common.Jsons;
import com.crown.expense.service.document.DocumentService;
import com.crown.expense.service.finance.FinanceService;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class FinanceServiceImpl implements FinanceService {
    private static final Logger log = LoggerFactory.getLogger(FinanceServiceImpl.class);
    private final FinanceMapper mapper;
    private final Jsons jsons;
    private final DocumentService documents;
    private final U9VoucherGateway u9;

    public FinanceServiceImpl(FinanceMapper mapper, Jsons jsons, DocumentService documents, U9VoucherGateway u9) {
        this.mapper = mapper;
        this.jsons = jsons;
        this.documents = documents;
        this.u9 = u9;
    }

    /** 执行业务处理；关键参数：actor。 */
    @Override
    public List<JsonNode> vouchers(Actor actor) {
        return mapper.vouchers(actor.organizationId()).stream().map(record -> {
                    ObjectNode row = jsons.object(jsons.parse((String) record.get("voucherJson")));
                    String pushStatus = (String) record.get("pushStatus");
                    row.put("id", (String) record.get("voucherId")); row.put("status", statusLabel(pushStatus));
                    row.put("pushStatus", pushStatus);
                    Object pushedAt = record.get("pushedAt");
                    if (pushedAt != null) row.put("pushTime", pushedAt.toString().replace('T', ' '));
                    return (JsonNode) row;
                }).toList();
    }

    /** 按页读取凭证列表。 */
    @Override
    public PageResult<JsonNode> pageVouchers(int pageNum, int pageSize, Actor actor) {
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        long total = mapper.countVouchers(actor.organizationId());
        long offset = (long) (safePage - 1) * safeSize;
        List<JsonNode> rows = mapper.pageVouchers(actor.organizationId(), safeSize, offset).stream().map(record -> {
            ObjectNode row = jsons.object(jsons.parse((String) record.get("voucherJson")));
            String pushStatus = (String) record.get("pushStatus");
            row.put("id", (String) record.get("voucherId")); row.put("status", statusLabel(pushStatus)); row.put("pushStatus", pushStatus);
            Object pushedAt = record.get("pushedAt");
            if (pushedAt != null) row.put("pushTime", pushedAt.toString().replace('T', ' '));
            return (JsonNode) row;
        }).toList();
        return new PageResult<>(safePage, safeSize, total, rows);
    }

    /** 执行业务处理；关键参数：type、id、actor。 */
    @Override
    public JsonNode preview(String type, String id, Actor actor) {
        documents.table(type);
        List<String> rows = mapper.voucherForDocument(actor.organizationId(), type, id);
        if (rows.isEmpty()) throw ApiException.notFound("该单据尚未生成凭证");
        return jsons.parse(rows.get(0));
    }

    @Transactional
    @Override
    /** 保存凭证分录确认内容；仅允许保存未推送凭证。 */
    public JsonNode saveVoucher(String id, JsonNode changes, Actor actor) {
        JsonNode lines = changes == null ? null : changes.path("lines");
        if (lines == null || !lines.isArray()) {
            throw ApiException.badRequest("凭证分录格式无效");
        }
        if (hasWireFeeLines(lines) && !hasWireFeePair(lines)) {
            throw ApiException.badRequest("电汇手续费分录不完整或借贷金额不一致");
        }
        if (!changes.path("wireFeeConfirmed").asBoolean(false)) {
            throw ApiException.badRequest("请确认电汇手续费分录");
        }
        List<Map<String, Object>> rows = mapper.voucherByIdOrNumber(actor.organizationId(), id);
        if (rows.isEmpty()) throw ApiException.notFound("凭证不存在");
        Map<String, Object> record = rows.get(0);
        if ("PUSHED".equals(String.valueOf(record.get("pushStatus")))) throw ApiException.conflict("凭证已推送，不能再修改");

        ObjectNode voucher = jsons.object(jsons.parse((String) record.get("voucherJson")));
        ArrayNode savedLines = jsons.array(lines);
        voucher.set("lines", savedLines);
        voucher.put("wireFeeConfirmed", true);
        voucher.put("debitTotal", totalOf(savedLines, "debitAmount", "debit"));
        voucher.put("creditTotal", totalOf(savedLines, "creditAmount", "credit"));
        String voucherId = String.valueOf(record.get("voucherId"));
        if (mapper.updateVoucherJson(actor.organizationId(), voucherId, jsons.write(voucher)) == 0) {
            List<Map<String, Object>> current = mapper.voucherByIdOrNumber(actor.organizationId(), voucherId);
            if (current.isEmpty()) throw ApiException.notFound("凭证不存在");
            if ("PUSHED".equals(String.valueOf(current.get(0).get("pushStatus")))) {
                throw ApiException.conflict("凭证已推送，不能再修改");
            }
        }
        return voucher;
    }

    @Transactional
    @Override
    /** 执行业务处理；关键参数：id、actor。 */
    public JsonNode push(String id, boolean allowWithoutWireFee, Actor actor) {
        List<java.util.Map<String,Object>> rows = mapper.voucherByIdOrNumber(actor.organizationId(), id);
        if (rows.isEmpty()) throw ApiException.notFound("凭证不存在");
        java.util.Map<String,Object> row = rows.get(0);
        if ("PUSHED".equals(row.get("pushStatus").toString())) throw ApiException.conflict("凭证已推送");
        JsonNode voucher = jsons.parse((String) row.get("voucherJson"));
        if (!voucher.path("wireFeeConfirmed").asBoolean(false) && !allowWithoutWireFee) {
            throw ApiException.conflict("电汇手续费尚未确认，请先确认或选择直接推送 U9");
        }
        if (hasWireFeeLines(voucher.path("lines")) && !hasWireFeePair(voucher.path("lines"))) {
            throw ApiException.conflict("电汇手续费分录不完整或借贷金额不一致");
        }
        log.info("推送凭证至 U9 voucherId={} actor={}", row.get("voucherId"), actor.id());
        ObjectNode payload = jsons.object(voucher);
        payload.remove("wireFeeConfirmed");
        for (JsonNode line : payload.path("lines")) {
            if (line.isObject()) {
                ObjectNode entry = (ObjectNode) line;
                entry.remove("wireFee");
                entry.remove("wireFeePairId");
                entry.remove("wireFeeSide");
            }
        }
        JsonNode response = u9.push(payload);
        mapper.markVoucherPushed(response == null ? null : jsons.write(response), (String) row.get("voucherId"));
        log.info("凭证推送完成 voucherId={}", row.get("voucherId"));
        ObjectNode result = jsons.object(response); result.put("voucherId", row.get("voucherId").toString()); result.put("pushStatus", "PUSHED");
        return result;
    }

    /** 执行业务处理；关键参数：body、actor。 */
    @Override
    public JsonNode verifyInvoices(JsonNode body, Actor actor) {
        ArrayNode invoices = jsons.array(body.path("invoices"));
        String documentId = jsons.text(body, "documentId", "");
        Set<String> seen = new HashSet<>();
        List<ObjectNode> results = new ArrayList<>();
        boolean allValid = true;
        for (JsonNode invoice : invoices) {
            String invoiceNo = jsons.text(invoice, "invoiceNo", "").trim();
            String normalized = invoiceNo.toUpperCase();
            boolean duplicateInRequest = !normalized.isBlank() && !seen.add(normalized);
            Integer claims = normalized.isBlank() ? 0 : mapper.invoiceClaimCount(actor.organizationId(), normalized, documentId);
            boolean duplicateClaim = claims != null && claims > 0;
            boolean valid = !invoiceNo.isBlank() && !duplicateInRequest && !duplicateClaim;
            ObjectNode result = jsons.mapper().createObjectNode(); result.put("invoiceNo", invoiceNo); result.put("valid", valid);
            result.put("message", valid ? "验真通过" : duplicateInRequest || duplicateClaim ? "该发票已重复报销" : "发票号码不能为空");
            results.add(result); allValid &= valid;
        }
        ObjectNode result = jsons.mapper().createObjectNode(); result.put("valid", allValid); result.set("results", jsons.mapper().valueToTree(results));
        result.put("message", allValid ? "发票验真通过" : "存在重复或无效发票"); return result;
    }

    /** 执行业务处理；关键参数：body、actor。 */
    @Override
    public JsonNode recognizeInvoice(JsonNode body, Actor actor) {
        throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "OCR 识票适配器尚未配置；接入发票识别服务后开放此接口");
    }

    @Transactional
    @Override
    /** 执行业务处理；关键参数：type、documentId、actor。 */
    public void claimInvoices(String type, String documentId, Actor actor) {
        JsonNode document = documents.findRaw(type, documentId);
        JsonNode rows = document.path("formData").path("expenseItems");
        if (!rows.isArray()) rows = document.path("formData").path("invoiceItems");
        if (!rows.isArray() || rows.isEmpty()) { releaseInvoices(type, documentId, actor); return; }
        Set<String> inserted = new HashSet<>();
        for (JsonNode invoice : rows) {
            String invoiceNo = jsons.text(invoice, "invoiceNo", "").trim();
            if (invoiceNo.isBlank()) continue;
            if (!inserted.add(invoiceNo.toUpperCase())) throw ApiException.conflict("单据内发票号码重复：" + invoiceNo);
            Integer count = mapper.invoiceClaimCount(actor.organizationId(), invoiceNo.toUpperCase(), documentId);
            if (count != null && count > 0) throw ApiException.conflict("发票已被其他单据使用：" + invoiceNo);
        }
        mapper.deleteInvoiceClaims(actor.organizationId(), type, documentId);
        inserted.clear();
        for (JsonNode invoice : rows) {
            String invoiceNo = jsons.text(invoice, "invoiceNo", "").trim();
            if (invoiceNo.isBlank() || !inserted.add(invoiceNo.toUpperCase())) continue;
            mapper.insertInvoiceClaim(actor.organizationId(), invoiceNo, type, documentId, jsons.write(invoice));
        }
    }

    @Transactional
    @Override
    /** 执行业务处理；关键参数：type、documentId、actor。 */
    public void releaseInvoices(String type, String documentId, Actor actor) {
        mapper.deleteInvoiceClaims(actor.organizationId(), type, documentId);
    }

    @Transactional
    @Override
    /** 创建或保存数据；关键参数：type、documentId、voucher。 */
    public JsonNode saveGeneratedVoucher(String type, String documentId, JsonNode voucher) {
        JsonNode document = documents.findRaw(type, documentId);
        String organizationId = document.path("organizationId").asText("1");
        List<String> existing = mapper.existingVoucherIds(organizationId, type, documentId);
        String id = existing.isEmpty() ? jsons.text(voucher, "id", UUID.randomUUID().toString()) : existing.get(0);
        ObjectNode body = jsons.object(voucher); body.put("id", id); body.put("documentType", type); body.put("documentId", documentId);
        body.put("documentNo", document.path("documentNo").asText());
        mapper.saveVoucher(id, organizationId, type, documentId, document.path("documentNo").asText(), jsons.write(body));
        return body;
    }

    private boolean hasWireFeePair(JsonNode lines) {
        if (lines == null || !lines.isArray()) return false;
        Map<String, List<JsonNode>> pairs = new HashMap<>();
        for (JsonNode line : lines) {
            String pairId = line.path("wireFeePairId").asText("");
            if (!line.path("wireFee").asBoolean(false) || pairId.isBlank()) continue;
            pairs.computeIfAbsent(pairId, ignored -> new ArrayList<>()).add(line);
        }
        return !pairs.isEmpty() && pairs.values().stream().allMatch(pair -> {
            if (pair.size() != 2) return false;
            JsonNode debit = pair.stream().filter(line -> "debit".equals(line.path("wireFeeSide").asText())).findFirst().orElse(null);
            JsonNode credit = pair.stream().filter(line -> "credit".equals(line.path("wireFeeSide").asText())).findFirst().orElse(null);
            return debit != null && credit != null && lineAmount(debit, "debitAmount", "debit")
                    .compareTo(lineAmount(credit, "creditAmount", "credit")) == 0;
        });
    }

    private boolean hasWireFeeLines(JsonNode lines) {
        if (lines == null || !lines.isArray()) return false;
        for (JsonNode line : lines) {
            if (line.path("wireFee").asBoolean(false) || !line.path("wireFeePairId").asText("").isBlank()) return true;
        }
        return false;
    }

    private BigDecimal totalOf(JsonNode lines, String field, String fallback) {
        BigDecimal total = BigDecimal.ZERO;
        for (JsonNode line : lines) total = total.add(lineAmount(line, field, fallback));
        return total;
    }

    private BigDecimal lineAmount(JsonNode line, String field, String fallback) {
        JsonNode value = line.path(field);
        if (value.isMissingNode() || value.isNull() || value.asText().isBlank()) value = line.path(fallback);
        String text = value.asText("0").replace(",", "").trim();
        if (text.isBlank()) return BigDecimal.ZERO;
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException ignored) {
            return BigDecimal.ZERO;
        }
    }

    /** 执行业务处理；关键参数：status。 */
    private String statusLabel(String status) {
        return switch (status) {
            case "PUSHED" -> "已推送";
            case "FAILED" -> "推送失败";
            case "GENERATED", "PENDING" -> "已生成";
            default -> status;
        };
    }
}
