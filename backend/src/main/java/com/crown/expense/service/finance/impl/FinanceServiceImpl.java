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
import com.crown.expense.service.config.ConfigService;
import com.crown.expense.service.document.DocumentService;
import com.crown.expense.service.finance.FinanceService;
import com.crown.expense.service.invoice.InvoiceDetailService;
import com.crown.expense.service.invoice.InvoiceOcrTaskService;
import com.crown.expense.service.resource.AccountSetService;
import com.crown.expense.service.resource.StaffService;
import com.crown.expense.pojo.resource.Department;
import com.crown.expense.pojo.resource.Staff;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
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
    private static final String ENGINEERING_EXPENSE_CASH_FLOW = "处置固定资产、无形资产和其他长期资产所收回的现金净额";
    private static final String OPERATING_EXPENSE_CASH_FLOW = "支付其他与经营活动有关的现金";
    private final FinanceMapper mapper;
    private final Jsons jsons;
    private final DocumentService documents;
    private final ConfigService configs;
    private final AccountSetService accountSets;
    private final StaffService staffService;
    private final U9VoucherGateway u9;
    private final InvoiceDetailService invoiceDetails;
    private final InvoiceVerifyGateway invoiceGateway;
    private final InvoiceOcrTaskService ocrTasks;

    public FinanceServiceImpl(FinanceMapper mapper, Jsons jsons, DocumentService documents, ConfigService configs,
                              AccountSetService accountSets, StaffService staffService, U9VoucherGateway u9,
                              InvoiceDetailService invoiceDetails, InvoiceVerifyGateway invoiceGateway,
                              InvoiceOcrTaskService ocrTasks) {
        this.mapper = mapper;
        this.jsons = jsons;
        this.documents = documents;
        this.configs = configs;
        this.accountSets = accountSets;
        this.staffService = staffService;
        this.u9 = u9;
        this.invoiceDetails = invoiceDetails;
        this.invoiceGateway = invoiceGateway;
        this.ocrTasks = ocrTasks;
    }

    /** 执行业务处理；关键参数：actor。 */
    @Override
    public List<JsonNode> vouchers(Actor actor) {
        return mapper.vouchers(actor.organizationId()).stream().map(this::voucherFromRecord).map(row -> (JsonNode) row).toList();
    }

    /** 按页读取凭证列表。 */
    @Override
    public PageResult<JsonNode> pageVouchers(int pageNum, int pageSize, String type, String summary, String department, String status, Actor actor) {
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        long offset = (long) (safePage - 1) * safeSize;
        List<Map<String, Object>> records = mapper.pageVouchers(actor.organizationId(), type, summary, department, status, safeSize, offset);
        long total = records.isEmpty() ? 0 : ((Number) records.get(0).get("totalCount")).longValue();
        List<JsonNode> rows = records.stream().map(this::voucherFromRecord).map(row -> (JsonNode) row).toList();
        return new PageResult<>(safePage, safeSize, total, rows);
    }

    /** 执行业务处理；关键参数：type、id、actor。 */
    @Override
    public JsonNode preview(String type, String id, Actor actor) {
        documents.table(type);
        List<Map<String, Object>> rows = mapper.voucherForDocument(actor.organizationId(), type, id);
        if (rows.isEmpty()) throw ApiException.notFound("该单据尚未生成凭证");
        return voucherFromRecord(rows.get(0));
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

        ObjectNode voucher = voucherFromRecord(record);
        ArrayNode savedLines = jsons.array(lines);
        voucher.set("lines", savedLines);
        voucher.put("wireFeeConfirmed", true);
        voucher.put("debitTotal", totalOf(savedLines, "debitAmount", "debit"));
        voucher.put("creditTotal", totalOf(savedLines, "creditAmount", "credit"));
        String voucherId = String.valueOf(record.get("voucherId"));
        if (mapper.updateVoucherEntries(actor.organizationId(), voucherId, jsons.write(savedLines),
                voucher.path("debitTotal").decimalValue(), voucher.path("creditTotal").decimalValue(), true) == 0) {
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
        if (!"PAID".equals(String.valueOf(row.get("paymentStatus")))) throw ApiException.conflict("单据尚未付款，暂不能推送 U9");
        JsonNode voucher = voucherFromRecord(row);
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
        mapper.markVoucherPushed((String) row.get("voucherId"));
        log.info("凭证推送完成 voucherId={}", row.get("voucherId"));
        ObjectNode result = jsons.object(response); result.put("voucherId", row.get("voucherId").toString()); result.put("pushStatus", "PUSHED");
        return result;
    }

    /**
     * 单张发票查验：校验发票要素，调用税局查验接口（或本地模拟），并把查验结果写入发票明细表。
     * 批量场景由前端并发调用本接口；发票号码是判重条件，已查验通过的发票不能被其他单据重复使用。
     */
    @Transactional
    @Override
    public JsonNode verifyInvoice(JsonNode body, Actor actor) {
        JsonNode invoice = body.path("invoice");
        if (!invoice.isObject() || invoice.size() == 0) throw ApiException.badRequest("请提供一张发票");
        String documentId = jsons.text(body, "documentId", "").trim();
        String documentType = jsons.text(body, "documentType", "REIMBURSEMENT").trim().toUpperCase();
        if (!documentId.isBlank()) documents.assertCanVerifyInvoices(documentType, documentId, actor);
        return verifyInvoiceRow(documentType, documentId, invoice, actor);
    }

    @Override
    @Transactional
    public JsonNode verifyInvoices(JsonNode body, Actor actor) {
        String documentId = jsons.text(body, "documentId", "").trim();
        String type = jsons.text(body, "documentType", "REIMBURSEMENT").trim().toUpperCase();
        JsonNode invoices = body.path("invoices");
        if (documentId.isBlank() || !invoices.isArray() || invoices.isEmpty() || invoices.size() > 20) {
            throw ApiException.badRequest("批量查验需要单据 ID，每批支持 1 至 20 张发票");
        }
        Set<String> numbers = new java.util.HashSet<>();
        for (JsonNode invoice : invoices) {
            if (!invoice.isObject() || invoice.isEmpty()) throw ApiException.badRequest("发票信息不能为空");
            String number = InvoiceDetailService.row(invoice).invoiceNo();
            if (!number.isBlank() && !numbers.add(number)) throw ApiException.badRequest("批次内发票号码重复：" + number);
        }
        documents.assertCanVerifyInvoices(type, documentId, actor);
        ObjectNode response = jsons.mapper().createObjectNode();
        var results = response.putArray("results");
        for (JsonNode invoice : invoices) {
            results.add(verifyInvoiceRow(type, documentId, invoice, actor));
        }
        return response;
    }

    private JsonNode verifyInvoiceRow(String documentType, String documentId, JsonNode invoice, Actor actor) {
        InvoiceDetailService.InvoiceRow row = InvoiceDetailService.row(invoice);
        String error = validateInvoiceRow(row);
        boolean valid = false;
        boolean reused = false;
        String message = null;
        if (error == null && !documentId.isBlank()) {
            InvoiceDetailService.InvoiceDetail own = invoiceDetails.findByDocumentAndInvoiceNo(
                    actor.organizationId(), documentType, documentId, row.invoiceNo());
            if (own != null && own.passed() && InvoiceDetailService.sameInvoice(own, row)) {
                valid = true;
                reused = true;
                message = "该发票已查验通过，无需重复查验";
            }
        }
        if (error == null && !reused) {
            InvoiceDetailService.InvoiceDetail other = invoiceDetails.findPassedByInvoiceNo(
                    actor.organizationId(), row.invoiceNo(), documentId);
            if (other != null) error = "该发票已被其他单据查验通过，不能重复使用";
        }
        if (error == null && !reused) {
            Integer claims = mapper.invoiceClaimCount(actor.organizationId(), row.invoiceNo(), documentId);
            if (claims != null && claims > 0) error = "该发票已被其他单据报销使用";
        }
        if (error != null) {
            valid = false;
            message = error;
        } else if (!reused) {
            // 专票/机动车/电子专票的查验金额取不含税金额，其余发票类型取含税金额。
            String verifyAmount = NET_AMOUNT_VERIFY_TYPES.contains(row.invoiceType())
                    ? row.netAmount().toPlainString() : row.amount().toPlainString();
            InvoiceVerifyGateway.Outcome outcome = invoiceGateway.verify(new InvoiceVerifyGateway.InvoiceQuery(
                    row.invoiceCode(), row.invoiceNo(), row.invoiceDate(), verifyAmount, row.checkCode()));
            valid = outcome != null && outcome.passed();
            message = outcome == null || outcome.message() == null || outcome.message().isBlank()
                    ? (valid ? "查验通过" : "未获取到查验结果") : outcome.message();
        }

        if (!documentId.isBlank() && !reused && !row.invoiceNo().isBlank()) {
            invoiceDetails.upsertVerification(actor.organizationId(), documentType, documentId, row,
                    valid ? "PASSED" : "FAILED", message);
        }

        ObjectNode result = jsons.mapper().createObjectNode();
        result.put("invoiceCode", row.invoiceCode());
        result.put("invoiceNo", row.invoiceNo());
        result.put("valid", valid);
        result.put("verifyStatus", valid ? "PASSED" : "FAILED");
        result.put("message", message);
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

    /** 发票 OCR 识读：登记识别任务，由前端轮询触发外部查询。 */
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

    /** 读取当前组织已登记的 OCR 任务状态及识别结果，不触发外部查询。 */
    @Override
    public JsonNode queryInvoiceOcr(JsonNode body, Actor actor) {
        return ocrResponse(ocrTasks.results(actor.organizationId(), ocrAttachmentIds(body)));
    }

    /** 前端轮询触发查询：到达 next_poll_at 的待识别任务会调用一次外部 OCR。 */
    @Override
    public JsonNode refreshInvoiceOcr(JsonNode body, Actor actor) {
        return ocrResponse(ocrTasks.refresh(actor.organizationId(), ocrAttachmentIds(body)));
    }

    private JsonNode ocrResponse(List<JsonNode> taskResults) {
        ObjectNode result = jsons.mapper().createObjectNode();
        ArrayNode results = result.putArray("results");
        taskResults.forEach(results::add);
        return result;
    }

    private List<String> ocrAttachmentIds(JsonNode body) {
        List<String> attachmentIds = new ArrayList<>();
        for (JsonNode idNode : jsons.array(body.path("attachmentIds"))) {
            String attachmentId = idNode.asText("").trim();
            if (!attachmentId.isBlank()) attachmentIds.add(attachmentId);
        }
        return attachmentIds;
    }

    @Transactional
    @Override
    /** 执行业务处理；关键参数：type、documentId、actor。 */
    public void claimInvoices(String type, String documentId, JsonNode formData, Actor actor) {
        JsonNode rows = formData.path("expenseItems");
        if (!rows.isArray()) rows = formData.path("invoiceItems");
        if (!rows.isArray() || rows.isEmpty()) { releaseInvoices(type, documentId, actor); return; }
        Map<String, String> numbers = new LinkedHashMap<>();
        for (JsonNode invoice : rows) {
            String invoiceNo = jsons.text(invoice, "invoiceNo", "").trim();
            if (invoiceNo.isBlank()) continue;
            String normalized = InvoiceDetailService.normalizeInvoiceNo(invoiceNo);
            if (numbers.putIfAbsent(normalized, invoiceNo) != null) {
                throw ApiException.conflict("单据内发票号码重复：" + invoiceNo);
            }
        }
        if (numbers.isEmpty()) {
            releaseInvoices(type, documentId, actor);
            return;
        }
        String claimed = mapper.findClaimedInvoice(actor.organizationId(), documentId, new ArrayList<>(numbers.keySet()));
        if (claimed != null) throw ApiException.conflict("发票已被其他单据使用：" + claimed);

        Map<String, String> detailIds = new HashMap<>();
        for (InvoiceDetailService.InvoiceDetail detail : invoiceDetails.byDocument(actor.organizationId(), type, documentId)) {
            detailIds.put(InvoiceDetailService.normalizeInvoiceNo(detail.invoiceNo()), detail.invoiceDetailId());
        }
        Map<String, String> claims = new LinkedHashMap<>();
        numbers.forEach((normalized, original) -> claims.put(original, detailIds.get(normalized)));
        mapper.deleteInvoiceClaims(actor.organizationId(), type, documentId);
        try {
            mapper.insertInvoiceClaims(actor.organizationId(), type, documentId, claims);
        } catch (DuplicateKeyException ex) {
            throw ApiException.conflict("发票已被其他单据使用，请重新核对发票号码");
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
    public void generateForApprovedDocument(String type, String documentId, Actor actor) {
        if ("PREAPPROVAL".equalsIgnoreCase(type)) return;

        JsonNode document = documents.findRaw(type, documentId);
        JsonNode formData = document.path("formData");
        String accountSetCode = document.path("accountSetCode").asText("");
        String departmentName = formData.path("department").asText(document.path("department").asText(""));
        List<Department> departmentRows = accountSets.departments(actor);
        Department department = departmentRows.stream()
                .filter(item -> departmentName.equals(item.getName()))
                .filter(item -> accountSetCode.isBlank() || accountSetCode.equals(item.getAccountSetCode()))
                .findFirst().orElse(null);
        String departmentCode = department == null ? "" : department.getCode();
        String departmentCategory = department == null ? "" : department.getCategory();

        String applicantId = document.path("applicantId").asText("");
        Staff applicantStaff = applicantId.isBlank() ? null : staffService.get(applicantId, actor);
        if (applicantStaff == null) {
            String applicantName = document.path("applicantName").asText("");
            if (!applicantName.isBlank()) {
                List<Staff> matches = staffService.list(actor).stream()
                        .filter(item -> applicantName.equals(item.getName()))
                        .toList();
                if (matches.size() == 1) applicantStaff = matches.get(0);
            }
        }
        if (applicantStaff == null && (applicantId.isBlank() || applicantId.equals(actor.id()))) {
            applicantStaff = staffService.getCurrent(actor);
        }
        String employeeStaffId = firstNonBlank(formData.path("auxiliaryEmployeeStaffId").asText(""),
                applicantStaff == null ? "" : applicantStaff.getId());
        String businessPersonStaffId = firstNonBlank(formData.path("auxiliaryBusinessPersonStaffId").asText(""),
                formData.path("auxiliaryBusinessPersonId").asText(""));
        String supplierCode = formData.path("auxiliarySupplierCode").asText("");
        String projectCode = formData.path("auxiliaryProjectCode").asText("");
        String firstBankAccount = firstPaymentBankAccount(formData);

        String nodeId = firstNonBlank(document.path("businessTypeId").asText(""),
                document.path("formId").asText(""), type);
        JsonNode catalog = configs.catalog(true);
        JsonNode catalogNode = findCatalogNode(catalog, nodeId);
        JsonNode mappings = catalogNode == null ? null : catalogNode.path("accountMappings");
        if (mappings == null || !mappings.isArray() || mappings.isEmpty()) {
            throw ApiException.badRequest("该单据尚未配置科目映射，无法生成凭证");
        }

        ArrayNode lines = jsons.mapper().createArrayNode();
        BigDecimal debitTotal = BigDecimal.ZERO;
        JsonNode expenseItems = formData.path("expenseItems");
        if (!expenseItems.isArray()) expenseItems = formData.path("invoiceItems");
        boolean engineeringExpense = isEngineeringDocument(type, nodeId, catalog);
        if (expenseItems.isArray() && !expenseItems.isEmpty()) {
            for (JsonNode expense : expenseItems) {
                BigDecimal gross = firstPositive(lineAmount(expense, "amount", "grossAmount"),
                        lineAmount(expense, "netAmount", "amountExcludingTax"));
                BigDecimal tax = firstPositive(lineAmount(expense, "taxAmount", "tax"), BigDecimal.ZERO);
                BigDecimal net = firstPositive(lineAmount(expense, "netAmount", "amountExcludingTax"),
                        gross.subtract(tax).max(BigDecimal.ZERO));
                if (net.signum() == 0 && tax.signum() == 0) continue;

                String feeType = firstNonBlank(expense.path("feeType").asText(""),
                        expense.path("feeTypeName").asText(""), expense.path("projectName").asText(""));
                JsonNode mapping = selectAccountMapping(mappings, feeType, accountSetCode, departmentCategory);
                ObjectNode expenseLine = accountLine(mapping, formData, departmentName, departmentCode,
                        employeeStaffId, supplierCode, projectCode, firstBankAccount, businessPersonStaffId,
                        expense.path("memo").asText(formData.path("summary").asText("")), net, BigDecimal.ZERO);
                lines.add(expenseLine);
                debitTotal = debitTotal.add(net);
                if (tax.signum() > 0) {
                    lines.add(taxLine(formData.path("summary").asText(""), tax));
                    debitTotal = debitTotal.add(tax);
                }
            }
        } else {
            BigDecimal amount = firstPositive(lineAmount(document, "totalAmount", "amount"),
                    lineAmount(formData, "amount", "totalAmount"));
            if (amount.signum() <= 0) throw ApiException.badRequest("单据金额为零，无法生成凭证");
            JsonNode mapping = selectAccountMapping(mappings,
                    firstNonBlank(formData.path("feeType").asText(""), catalogNode.path("name").asText("")),
                    accountSetCode, departmentCategory);
            lines.add(accountLine(mapping, formData, departmentName, departmentCode, employeeStaffId,
                    supplierCode, projectCode, firstBankAccount, businessPersonStaffId,
                    formData.path("summary").asText(document.path("summary").asText("")), amount, BigDecimal.ZERO));
            debitTotal = amount;
        }

        if (lines.isEmpty() || debitTotal.signum() <= 0) {
            throw ApiException.badRequest("没有可生成的凭证借方分录");
        }

        JsonNode paymentDetails = formData.path("paymentDetails");
        BigDecimal paymentTotal = paymentDetails.isArray() ? totalOf(paymentDetails, "amount", "paymentAmount") : BigDecimal.ZERO;
        if (paymentDetails.isArray() && !paymentDetails.isEmpty() && paymentTotal.compareTo(debitTotal) == 0) {
            for (JsonNode payment : paymentDetails) {
                BigDecimal amount = lineAmount(payment, "amount", "paymentAmount");
                if (amount.signum() <= 0) continue;
                lines.add(bankLine(formData.path("summary").asText(document.path("summary").asText("")),
                        payment.path("bankAccount").asText(""), amount, cashFlowName(engineeringExpense)));
            }
        } else {
            lines.add(bankLine(formData.path("summary").asText(document.path("summary").asText("")),
                    firstBankAccount, debitTotal, cashFlowName(engineeringExpense)));
        }

        ObjectNode voucher = jsons.mapper().createObjectNode();
        voucher.put("id", UUID.randomUUID().toString());
        voucher.put("documentNo", document.path("documentNo").asText(""));
        voucher.put("documentType", type.toUpperCase());
        voucher.put("documentTypeName", document.path("documentTypeName").asText(""));
        voucher.put("summary", formData.path("summary").asText(document.path("summary").asText("")));
        voucher.put("department", departmentName);
        voucher.put("accountSetCode", accountSetCode);
        voucher.put("accountBookCode", "001");
        voucher.put("voucherTypeCode", "01");
        voucher.put("amount", debitTotal);
        voucher.put("wireFeeConfirmed", false);
        voucher.put("debitTotal", debitTotal);
        voucher.put("creditTotal", debitTotal);
        voucher.set("lines", lines);
        saveGeneratedVoucher(type.toUpperCase(), documentId, voucher);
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
        mapper.saveVoucher(voucherParameters(id, organizationId, type, documentId, body));
        return body;
    }

    private ObjectNode voucherFromRecord(Map<String, Object> record) {
        ObjectNode voucher = jsons.mapper().createObjectNode();
        String voucherId = text(record.get("voucherId"));
        String documentType = text(record.get("documentType"));
        String documentId = text(record.get("documentId"));
        String documentNo = text(record.get("documentNo"));
        String pushStatus = firstNonBlank(text(record.get("pushStatus")), "GENERATED");
        String paymentStatus = firstNonBlank(text(record.get("paymentStatus")), "UNPAID");
        voucher.put("id", voucherId);
        voucher.put("documentType", documentType);
        voucher.put("documentId", documentId);
        voucher.put("documentNo", documentNo);
        voucher.put("documentTypeName", text(record.get("documentTypeName")));
        voucher.put("voucherType", text(record.get("voucherType")));
        voucher.put("voucherNo", text(record.get("voucherNo")));
        voucher.put("summary", text(record.get("summary")));
        voucher.put("department", text(record.get("department")));
        voucher.put("accountSetCode", text(record.get("accountSetCode")));
        voucher.put("accountBookCode", firstNonBlank(text(record.get("accountBookCode")), "001"));
        voucher.put("voucherTypeCode", firstNonBlank(text(record.get("voucherTypeCode")), "01"));
        voucher.put("payeeName", text(record.get("payeeName")));
        voucher.put("bankAccount", text(record.get("bankAccount")));
        voucher.put("ukeyReviewer", text(record.get("ukeyReviewer")));
        voucher.put("attachmentCount", integer(record.get("attachmentCount")));
        voucher.put("preparer", text(record.get("preparer")));
        voucher.put("reviewer", text(record.get("reviewer")));
        voucher.put("wireFeeConfirmed", booleanValue(record.get("wireFeeConfirmed")));
        putDecimal(voucher, "amount", record.get("amount"));
        putDecimal(voucher, "debitTotal", record.get("debitTotal"));
        putDecimal(voucher, "creditTotal", record.get("creditTotal"));
        voucher.put("pushStatus", pushStatus);
        voucher.put("paymentStatus", paymentStatus);
        voucher.put("status", statusLabel(pushStatus, paymentStatus));
        putTime(voucher, "paidAt", record.get("paidAt"));
        putTime(voucher, "pushTime", record.get("pushedAt"));
        putTime(voucher, "voucherCreatedAt", record.get("voucherCreatedAt"));
        JsonNode lines = jsonValue(record.get("entriesJson"));
        voucher.set("lines", lines != null && lines.isArray() ? lines : jsons.mapper().createArrayNode());
        return voucher;
    }

    private Map<String, Object> voucherParameters(String id, String organizationId, String type,
                                                  String documentId, JsonNode voucher) {
        Map<String, Object> values = new HashMap<>();
        values.put("id", id);
        values.put("organizationId", organizationId);
        values.put("documentType", type);
        values.put("documentId", documentId);
        values.put("documentNo", jsons.text(voucher, "documentNo", ""));
        values.put("documentTypeName", jsons.text(voucher, "documentTypeName", ""));
        values.put("voucherType", jsons.text(voucher, "voucherType", ""));
        values.put("voucherNo", jsons.text(voucher, "voucherNo", ""));
        values.put("summary", jsons.text(voucher, "summary", ""));
        values.put("department", jsons.text(voucher, "department", ""));
        values.put("accountSetCode", jsons.text(voucher, "accountSetCode", ""));
        values.put("accountBookCode", jsons.text(voucher, "accountBookCode", "001"));
        values.put("voucherTypeCode", jsons.text(voucher, "voucherTypeCode", "01"));
        values.put("amount", decimal(voucher, "amount"));
        values.put("debitTotal", decimal(voucher, "debitTotal"));
        values.put("creditTotal", decimal(voucher, "creditTotal"));
        values.put("payeeName", jsons.text(voucher, "payeeName", ""));
        values.put("bankAccount", jsons.text(voucher, "bankAccount", ""));
        values.put("ukeyReviewer", jsons.text(voucher, "ukeyReviewer", ""));
        values.put("attachmentCount", voucher.path("attachmentCount").asInt(0));
        values.put("preparer", jsons.text(voucher, "preparer", ""));
        values.put("reviewer", jsons.text(voucher, "reviewer", ""));
        values.put("wireFeeConfirmed", voucher.path("wireFeeConfirmed").asBoolean(false));
        JsonNode entries = voucher.path("lines");
        values.put("entriesJson", jsons.write(entries.isArray() ? entries : jsons.mapper().createArrayNode()));
        return values;
    }

    private JsonNode jsonValue(Object value) {
        if (value == null) return null;
        if (value instanceof JsonNode node) return node;
        if (value instanceof byte[] bytes) return jsons.parse(new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
        return jsons.parse(value.toString());
    }

    private String text(Object value) {
        return value == null ? "" : value.toString();
    }

    private int integer(Object value) {
        if (value instanceof Number number) return number.intValue();
        try { return Integer.parseInt(text(value)); } catch (NumberFormatException ignored) { return 0; }
    }

    private boolean booleanValue(Object value) {
        if (value instanceof Boolean bool) return bool;
        if (value instanceof Number number) return number.intValue() != 0;
        return "1".equals(value) || "true".equalsIgnoreCase(text(value));
    }

    private BigDecimal decimal(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isNumber()) return value.decimalValue();
        String text = value.asText("").trim();
        if (text.isBlank()) return BigDecimal.ZERO;
        try { return new BigDecimal(text); } catch (NumberFormatException ignored) { return BigDecimal.ZERO; }
    }

    private void putDecimal(ObjectNode target, String field, Object value) {
        if (value == null) {
            target.put(field, BigDecimal.ZERO);
            return;
        }
        try { target.put(field, value instanceof BigDecimal decimal ? decimal : new BigDecimal(value.toString())); }
        catch (NumberFormatException ignored) { target.put(field, BigDecimal.ZERO); }
    }

    private void putTime(ObjectNode target, String field, Object value) {
        if (value != null) target.put(field, value.toString().replace('T', ' '));
    }

    private JsonNode findCatalogNode(JsonNode nodes, String id) {
        if (nodes == null || !nodes.isArray()) return null;
        for (JsonNode node : nodes) {
            if (id.equals(node.path("id").asText()) || id.equals(node.path("formId").asText())) return node;
            JsonNode child = findCatalogNode(node.path("children"), id);
            if (child != null) return child;
        }
        return null;
    }

    private JsonNode selectAccountMapping(JsonNode mappings, String feeType, String accountSetCode, String departmentCategory) {
        List<JsonNode> candidates = new ArrayList<>();
        for (JsonNode mapping : mappings) {
            String mappingAccountSet = mapping.path("accountSetCode").asText("");
            String mappingCategory = mapping.path("departmentFeeCategory").asText("");
            if (!mappingAccountSet.isBlank() && !mappingAccountSet.equals(accountSetCode)) continue;
            if (!mappingCategory.isBlank() && !mappingCategory.equals(departmentCategory)) continue;
            candidates.add(mapping);
        }
        if (!accountSetCode.isBlank()) {
            List<JsonNode> exactAccountSet = candidates.stream()
                    .filter(mapping -> accountSetCode.equals(mapping.path("accountSetCode").asText(""))).toList();
            if (!exactAccountSet.isEmpty()) candidates = new ArrayList<>(exactAccountSet);
        }
        if (!departmentCategory.isBlank()) {
            List<JsonNode> exactCategory = candidates.stream()
                    .filter(mapping -> departmentCategory.equals(mapping.path("departmentFeeCategory").asText(""))).toList();
            if (!exactCategory.isEmpty()) candidates = new ArrayList<>(exactCategory);
        }
        if (!feeType.isBlank()) {
            List<JsonNode> exact = candidates.stream().filter(mapping -> mappingMatchesFee(mapping, feeType)).toList();
            if (exact.size() == 1) return exact.get(0);
            if (exact.size() > 1) throw ApiException.badRequest("费用类型“" + feeType + "”对应多个科目映射，请检查配置");
        }
        if (candidates.size() == 1) return candidates.get(0);
        if (candidates.isEmpty()) {
            throw ApiException.badRequest("未找到费用类型“" + feeType + "”对应的科目映射");
        }
        throw ApiException.badRequest("费用类型“" + feeType + "”对应多个科目映射，无法唯一确定凭证科目");
    }

    private boolean mappingMatchesFee(JsonNode mapping, String feeType) {
        if (feeType.equals(mapping.path("feeType").asText(""))) return true;
        String id = mapping.path("id").asText("");
        int separator = id.indexOf("-SET-");
        return separator > 0 && feeType.equals(id.substring(0, separator));
    }

    private ObjectNode accountLine(JsonNode mapping, JsonNode formData, String departmentName, String departmentCode,
                                   String employeeStaffId, String supplierCode, String projectCode, String bankAccount,
                                   String businessPersonStaffId, String summary, BigDecimal debit, BigDecimal credit) {
        String baseCode = mapping.path("subjectCode").asText("");
        if (baseCode.isBlank()) throw ApiException.badRequest("科目映射缺少科目代码，无法生成凭证");
        boolean supplier = hasAuxiliary(mapping, "供应商");
        boolean department = hasAuxiliary(mapping, "部门");
        boolean employee = hasAuxiliary(mapping, "员工") || hasAuxiliary(mapping, "个人");
        boolean project = hasAuxiliary(mapping, "项目");
        boolean bank = hasAuxiliary(mapping, "银行账号") || hasAuxiliary(mapping, "银行卡");
        boolean businessPerson = hasAuxiliary(mapping, "业务员");

        String combinedCode = accountCombinationCode(baseCode,
                supplier ? requireAuxiliary(supplierCode, "供应商") : "0",
                department ? requireAuxiliary(departmentCode, "部门") : "0",
                employee ? requireAuxiliary(employeeStaffId, "员工") : "0",
                project ? requireAuxiliary(projectCode, "项目") : "0",
                bank ? requireAuxiliary(bankAccount, "银行账号") : "0",
                businessPerson ? requireAuxiliary(businessPersonStaffId, "业务员") : "0");

        List<String> auxiliaryDisplay = new ArrayList<>();
        if (supplier) auxiliaryDisplay.add("供应商 " + firstNonBlank(formData.path("auxiliarySupplierName").asText(""), supplierCode));
        if (department) auxiliaryDisplay.add("部门 " + departmentName);
        if (employee) auxiliaryDisplay.add("员工 " + employeeStaffId);
        if (project) auxiliaryDisplay.add("项目 " + firstNonBlank(formData.path("auxiliaryProjectName").asText(""), projectCode));
        if (bank) auxiliaryDisplay.add("银行账号 " + bankAccount);
        if (businessPerson) auxiliaryDisplay.add("业务员 " + firstNonBlank(formData.path("auxiliaryBusinessPersonName").asText(""), businessPersonStaffId));

        String subject = mapping.path("subjectName").asText(baseCode);
        if (!auxiliaryDisplay.isEmpty()) subject += "｜" + String.join("┆", auxiliaryDisplay);
        ObjectNode line = jsons.mapper().createObjectNode();
        line.put("summary", summary);
        line.put("subject", subject);
        line.put("subjectName", subject);
        line.put("accountingSubjectDisplayName", subject);
        line.put("subjectCode", combinedCode);
        line.put("accountingCode", combinedCode);
        line.put("auxiliaryAccounting", String.join("；", auxiliaryDisplay));
        line.put("cashFlowName", "");
        line.put("debitAmount", debit);
        line.put("creditAmount", credit);
        return line;
    }

    private ObjectNode taxLine(String summary, BigDecimal debit) {
        ObjectNode line = jsons.mapper().createObjectNode();
        line.put("summary", summary);
        line.put("subject", "应交税费┆应交增值税┆进项税额");
        line.put("subjectName", "应交税费┆应交增值税┆进项税额");
        line.put("accountingSubjectDisplayName", "应交税费┆应交增值税┆进项税额");
        line.put("subjectCode", "22210101|0|0|0|0|0|0|0");
        line.put("accountingCode", "22210101|0|0|0|0|0|0|0");
        line.put("auxiliaryAccounting", "");
        line.put("cashFlowName", "");
        line.put("debitAmount", debit);
        line.put("creditAmount", BigDecimal.ZERO);
        return line;
    }

    private ObjectNode bankLine(String summary, String bankAccount, BigDecimal credit, String cashFlowName) {
        String safeBankAccount = bankAccount == null ? "" : bankAccount.trim();
        String subject = "银行存款┆基本帐户" + (safeBankAccount.isBlank() ? "" : "｜银行账号 " + safeBankAccount);
        String code = accountCombinationCode("100201", "0", "0", "0", "0",
                safeBankAccount.isBlank() ? "0" : safeBankAccount, "0");
        ObjectNode line = jsons.mapper().createObjectNode();
        line.put("summary", summary);
        line.put("subject", subject);
        line.put("subjectName", subject);
        line.put("accountingSubjectDisplayName", subject);
        line.put("subjectCode", code);
        line.put("accountingCode", code);
        line.put("auxiliaryAccounting", safeBankAccount.isBlank() ? "" : "银行账号 " + safeBankAccount);
        line.put("cashFlowName", cashFlowName);
        line.put("debitAmount", BigDecimal.ZERO);
        line.put("creditAmount", credit);
        return line;
    }

    private String accountCombinationCode(String base, String supplier, String department, String employee,
                                          String project, String bankAccount, String businessPerson) {
        return String.join("|", base, "0", supplier, department, employee, project, bankAccount, businessPerson);
    }

    private String cashFlowName(boolean engineeringExpense) {
        return engineeringExpense ? ENGINEERING_EXPENSE_CASH_FLOW : OPERATING_EXPENSE_CASH_FLOW;
    }

    private boolean isEngineeringDocument(String documentType, String nodeId, JsonNode catalog) {
        if ("ADVANCE".equalsIgnoreCase(documentType)) {
            return "engineering-advance".equals(nodeId);
        }
        if (!"REIMBURSEMENT".equalsIgnoreCase(documentType)) return false;
        return isUnderCatalogFolder(catalog, nodeId, "reimbursement-engineering", false);
    }

    private boolean isUnderCatalogFolder(JsonNode nodes, String targetId, String folderId, boolean insideFolder) {
        if (nodes == null || !nodes.isArray()) return false;
        for (JsonNode node : nodes) {
            String id = node.path("id").asText("");
            boolean inFolder = insideFolder || folderId.equals(id);
            if (targetId.equals(id) || targetId.equals(node.path("formId").asText(""))) return inFolder;
            if (isUnderCatalogFolder(node.path("children"), targetId, folderId, inFolder)) return true;
        }
        return false;
    }

    private boolean hasAuxiliary(JsonNode mapping, String type) {
        JsonNode values = mapping.path("auxiliaryAccounting");
        if (!values.isArray()) values = mapping.path("auxiliary");
        if (!values.isArray()) return false;
        for (JsonNode value : values) {
            String label = value.asText();
            if (type.equals(label) || ("员工".equals(type) && "个人".equals(label))
                    || ("银行账号".equals(type) && "银行卡".equals(label))) return true;
        }
        return false;
    }

    private String requireAuxiliary(String value, String label) {
        if (value == null || value.isBlank()) throw ApiException.badRequest("缺少" + label + "辅助核算信息，无法生成凭证");
        return value.trim();
    }

    private String firstPaymentBankAccount(JsonNode formData) {
        JsonNode payments = formData.path("paymentDetails");
        if (payments.isArray()) {
            for (JsonNode payment : payments) {
                String account = payment.path("bankAccount").asText("").trim();
                if (!account.isBlank()) return account;
            }
        }
        return formData.path("bankAccount").asText("").trim();
    }

    private BigDecimal firstPositive(BigDecimal first, BigDecimal second) {
        return first != null && first.signum() > 0 ? first : second == null ? BigDecimal.ZERO : second;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) if (value != null && !value.isBlank()) return value.trim();
        return "";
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
    private String statusLabel(String status, String paymentStatus) {
        if ("UNPAID".equalsIgnoreCase(paymentStatus)) return "未付款";
        return switch (status) {
            case "PUSHED", "SUCCESS", "COMPLETED" -> "已推送";
            case "FAILED", "PUSH_FAILED", "ERROR" -> "推送失败";
            case "GENERATED", "PENDING" -> "已生成";
            default -> status;
        };
    }
}
