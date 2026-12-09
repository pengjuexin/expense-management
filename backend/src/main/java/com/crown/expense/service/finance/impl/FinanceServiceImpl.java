/**
 * 业务服务实现：执行业务规则，并通过 Mapper 或集成接口访问数据。
 */
package com.crown.expense.service.finance.impl;

import com.crown.expense.dao.finance.FinanceMapper;
import com.crown.expense.integration.finance.U9VoucherGateway;
import com.crown.expense.integration.invoice.InvoiceVerifyGateway;
import com.crown.expense.common.ApiException;
import com.crown.expense.common.PageResult;
import com.crown.expense.common.Jsons;
import com.crown.expense.service.document.DocumentService;
import com.crown.expense.service.finance.FinanceService;
import com.crown.expense.service.invoice.InvoiceDetailService;
import com.crown.expense.service.invoice.InvoiceOcrTaskService;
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
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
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
    /** 发票类型编码，与前端下拉框及税局查验口径保持一致。 */
    private static final Set<String> INVOICE_TYPES = Set.of(
            "01", "02", "03", "04", "08", "10", "11", "14", "15", "61", "72", "83");
    /** 这些发票类型必须填写金额(含税)和不含税金额。 */
    private static final Set<String> NET_AMOUNT_REQUIRED_TYPES = Set.of("01", "03", "08", "15");
    /** 这些发票类型的查验金额(je)取不含税金额，其余类型取金额(含税)。 */
    private static final Set<String> NET_AMOUNT_VERIFY_TYPES = Set.of("01", "03", "08");
    /** 这些发票类型必须填写 6 位校验码。 */
    private static final Set<String> CHECK_CODE_REQUIRED_TYPES = Set.of("04", "10", "11", "14");
    private final FinanceMapper mapper;
    private final Jsons jsons;
    private final DocumentService documents;
    private final U9VoucherGateway u9;
    private final InvoiceDetailService invoiceDetails;
    private final InvoiceVerifyGateway invoiceGateway;
    private final InvoiceOcrTaskService ocrTasks;

    public FinanceServiceImpl(FinanceMapper mapper, Jsons jsons, DocumentService documents, U9VoucherGateway u9,
                              InvoiceDetailService invoiceDetails, InvoiceVerifyGateway invoiceGateway,
                              InvoiceOcrTaskService ocrTasks) {
        this.mapper = mapper;
        this.jsons = jsons;
        this.documents = documents;
        this.u9 = u9;
        this.invoiceDetails = invoiceDetails;
        this.invoiceGateway = invoiceGateway;
        this.ocrTasks = ocrTasks;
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

    /**
     * 发票查验：校验发票要素，调用税局查验接口（或本地模拟），并把查验结果写入发票明细表。
     * 发票号码是判重条件；已查验通过的发票不能被其他单据重复使用。
     */
    @Transactional
    @Override
    public JsonNode verifyInvoices(JsonNode body, Actor actor) {
        ArrayNode invoices = jsons.array(body.path("invoices"));
        if (invoices.isEmpty()) throw ApiException.badRequest("请至少提供一张发票");
        String documentId = jsons.text(body, "documentId", "").trim();
        String documentType = jsons.text(body, "documentType", "REIMBURSEMENT").trim().toUpperCase();
        if (!documentId.isBlank()) {
            documents.table(documentType);
            JsonNode document = documents.findRaw(documentType, documentId);
            if (!actor.organizationId().equals(document.path("organizationId").asText())
                    || !actor.id().equals(document.path("applicantId").asText())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "仅申请人可以查验此单据的发票");
            }
            if (!List.of("DRAFT", "RETURNED").contains(document.path("status").asText())) {
                throw ApiException.conflict("当前单据状态不允许查验发票");
            }
        }

        int size = invoices.size();
        List<InvoiceDetailService.InvoiceRow> rows = new ArrayList<>(size);
        Map<String, Integer> invoiceNoCounts = new HashMap<>();
        for (JsonNode invoice : invoices) {
            InvoiceDetailService.InvoiceRow row = InvoiceDetailService.row(invoice);
            rows.add(row);
            if (!row.invoiceNo().isBlank()) {
                invoiceNoCounts.put(row.invoiceNo(), invoiceNoCounts.getOrDefault(row.invoiceNo(), 0) + 1);
            }
        }

        boolean[] valid = new boolean[size];
        boolean[] reused = new boolean[size];
        String[] messages = new String[size];
        List<Integer> verifyIndexes = new ArrayList<>();
        List<InvoiceVerifyGateway.InvoiceQuery> queries = new ArrayList<>();
        for (int index = 0; index < size; index++) {
            InvoiceDetailService.InvoiceRow row = rows.get(index);
            String error = validateInvoiceRow(row);
            if (error == null && invoiceNoCounts.getOrDefault(row.invoiceNo(), 0) > 1) {
                error = "本次提交中发票号码重复：" + row.invoiceNo();
            }
            if (error == null && !documentId.isBlank()) {
                InvoiceDetailService.InvoiceDetail own = invoiceDetails.findByDocumentAndInvoiceNo(
                        actor.organizationId(), documentType, documentId, row.invoiceNo());
                if (own != null && own.passed() && InvoiceDetailService.sameInvoice(own, row)) {
                    valid[index] = true;
                    reused[index] = true;
                    messages[index] = "该发票已查验通过，无需重复查验";
                    continue;
                }
                InvoiceDetailService.InvoiceDetail other = invoiceDetails.findPassedByInvoiceNo(
                        actor.organizationId(), row.invoiceNo(), documentId);
                if (other != null) error = "该发票已被其他单据查验通过，不能重复使用";
            }
            if (error == null) {
                Integer claims = mapper.invoiceClaimCount(actor.organizationId(), row.invoiceNo(), documentId);
                if (claims != null && claims > 0) error = "该发票已被其他单据报销使用";
            }
            if (error != null) {
                valid[index] = false;
                messages[index] = error;
            } else {
                verifyIndexes.add(index);
                // 专票/机动车/电子专票的查验金额取不含税金额，其余发票类型取含税金额。
                String verifyAmount = NET_AMOUNT_VERIFY_TYPES.contains(row.invoiceType())
                        ? row.netAmount().toPlainString() : row.amount().toPlainString();
                queries.add(new InvoiceVerifyGateway.InvoiceQuery(row.invoiceCode(), row.invoiceNo(),
                        row.invoiceDate(), verifyAmount, row.checkCode()));
            }
        }

        if (!queries.isEmpty()) {
            List<InvoiceVerifyGateway.Outcome> outcomes = invoiceGateway.verify(queries);
            for (int offset = 0; offset < verifyIndexes.size(); offset++) {
                int index = verifyIndexes.get(offset);
                if (offset < outcomes.size()) {
                    valid[index] = outcomes.get(offset).passed();
                    messages[index] = outcomes.get(offset).message();
                } else {
                    valid[index] = false;
                    messages[index] = "未获取到查验结果";
                }
            }
        }

        if (!documentId.isBlank()) {
            // 同一单据内同一发票号码只保留一条明细（重复项已在结果中标记失败）。
            Set<String> persisted = new HashSet<>();
            for (int index = 0; index < size; index++) {
                // 已查验通过且信息未变化的发票保留原查验结果和查验时间。
                if (reused[index]) continue;
                String invoiceNo = rows.get(index).invoiceNo();
                if (invoiceNo.isBlank() || !persisted.add(invoiceNo)) continue;
                invoiceDetails.upsertVerification(actor.organizationId(), documentType, documentId, rows.get(index),
                        valid[index] ? "PASSED" : "FAILED", messages[index]);
            }
        }

        boolean allValid = true;
        ArrayNode results = jsons.mapper().createArrayNode();
        for (int index = 0; index < size; index++) {
            ObjectNode result = results.addObject();
            result.put("invoiceCode", rows.get(index).invoiceCode());
            result.put("invoiceNo", rows.get(index).invoiceNo());
            result.put("valid", valid[index]);
            result.put("verifyStatus", valid[index] ? "PASSED" : "FAILED");
            result.put("message", messages[index]);
            allValid &= valid[index];
        }
        ObjectNode result = jsons.mapper().createObjectNode();
        result.put("valid", allValid);
        result.set("results", results);
        result.put("message", allValid ? "发票查验通过" : "存在未通过查验的发票");
        return result;
    }

    /** 校验单张发票的必填要素、长度、日期格式和金额精度。 */
    private String validateInvoiceRow(InvoiceDetailService.InvoiceRow row) {
        if (!INVOICE_TYPES.contains(row.invoiceType())) return "请选择有效的发票类型";
        if (row.invoiceCode().isBlank()) return "发票代码不能为空";
        if (row.invoiceCode().length() > 32) return "发票代码长度不能超过32个字符";
        if (row.invoiceNo().isBlank()) return "发票号码不能为空";
        if (row.invoiceNo().length() > 64) return "发票号码长度不能超过64个字符";
        if (row.taxRate().isBlank()) return "税率不能为空";
        if (row.taxRate().length() > 32) return "税率长度不能超过32个字符";
        if (row.checkCode().length() > 64) return "校验码长度不能超过64个字符";
        if (row.invoiceDate().isBlank()) return "开票日期不能为空";
        try {
            LocalDate.parse(row.invoiceDate());
        } catch (DateTimeParseException exception) {
            return "开票日期格式应为 yyyy-MM-dd";
        }
        String amountError = validateInvoiceAmount(row.amount(), "金额(含税)");
        if (amountError != null) return amountError;
        String taxError = validateInvoiceAmount(row.taxAmount(), "税额");
        if (taxError != null) return taxError;
        if (NET_AMOUNT_REQUIRED_TYPES.contains(row.invoiceType())) {
            String netError = validateInvoiceAmount(row.netAmount(), "不含税金额");
            if (netError != null) return netError;
        }
        if (CHECK_CODE_REQUIRED_TYPES.contains(row.invoiceType())) {
            if (row.checkCode().isBlank()) return "校验码不能为空";
            if (!row.checkCode().matches("\\d{6}")) return "校验码应为 6 位数字";
        }
        return null;
    }

    private String validateInvoiceAmount(BigDecimal amount, String label) {
        if (amount == null) return label + "不能为空";
        if (amount.signum() < 0) return label + "不能为负数";
        if (amount.scale() > 2) return label + "最多保留两位小数";
        if (amount.compareTo(new BigDecimal("9999999999999999.99")) > 0) return label + "超出允许范围";
        return null;
    }

    /** 发票 OCR 识读：登记识别任务，由后台 Quartz 定时任务查询识别结果。 */
    @Override
    public JsonNode recognizeInvoice(JsonNode body, Actor actor) {
        String attachmentId = jsons.text(body, "attachmentId", "").trim();
        if (attachmentId.isBlank()) throw ApiException.badRequest("发票附件不能为空");
        ocrTasks.submit(actor.organizationId(), attachmentId);
        ObjectNode result = jsons.mapper().createObjectNode();
        result.put("attachmentId", attachmentId);
        result.put("status", "PENDING");
        result.put("message", "OCR 识别中");
        result.set("items", jsons.mapper().createArrayNode());
        return result;
    }

    /** 读取当前组织已登记的 OCR 任务状态及识别结果，外部查询由后台定时任务执行。 */
    @Override
    public JsonNode queryInvoiceOcr(JsonNode body, Actor actor) {
        List<String> attachmentIds = new ArrayList<>();
        for (JsonNode idNode : jsons.array(body.path("attachmentIds"))) {
            String attachmentId = idNode.asText("").trim();
            if (!attachmentId.isBlank()) attachmentIds.add(attachmentId);
        }
        ObjectNode result = jsons.mapper().createObjectNode();
        ArrayNode results = result.putArray("results");
        ocrTasks.results(actor.organizationId(), attachmentIds).forEach(results::add);
        return result;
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
            InvoiceDetailService.InvoiceDetail detail = invoiceDetails.findByDocumentAndInvoiceNo(
                    actor.organizationId(), type, documentId, invoiceNo);
            mapper.insertInvoiceClaim(actor.organizationId(), invoiceNo, type, documentId,
                    detail == null ? null : detail.invoiceDetailId());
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
