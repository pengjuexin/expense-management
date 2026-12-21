/**
 * 发票明细业务接口：维护发票与申请单的关联、查验结果和提交前校验。
 */
package com.crown.expense.service.invoice;


import com.crown.expense.common.Java8Compat;
import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public interface InvoiceDetailService {
    DateTimeFormatter DASHED_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    DateTimeFormatter COMPACT_DATE = DateTimeFormatter.BASIC_ISO_DATE;

    /** 发票业务字段，发票号码统一使用大写判重。 */
    final class InvoiceRow {
        private final String invoiceType;
        private final String invoiceCode;
        private final String invoiceNo;
        private final String taxRate;
        private final String invoiceDate;
        private final BigDecimal amount;
        private final BigDecimal taxAmount;
        private final BigDecimal netAmount;
        private final String checkCode;

        public InvoiceRow(String invoiceType, String invoiceCode, String invoiceNo, String taxRate, String invoiceDate,
                          BigDecimal amount, BigDecimal taxAmount, BigDecimal netAmount, String checkCode) {
            this.invoiceType = invoiceType;
            this.invoiceCode = invoiceCode;
            this.invoiceNo = invoiceNo;
            this.taxRate = taxRate;
            this.invoiceDate = invoiceDate;
            this.amount = amount;
            this.taxAmount = taxAmount;
            this.netAmount = netAmount;
            this.checkCode = checkCode;
        }

        public String invoiceType() { return invoiceType; }

        public String invoiceCode() { return invoiceCode; }

        public String invoiceNo() { return invoiceNo; }

        public String taxRate() { return taxRate; }

        public String invoiceDate() { return invoiceDate; }

        public BigDecimal amount() { return amount; }

        public BigDecimal taxAmount() { return taxAmount; }

        public BigDecimal netAmount() { return netAmount; }

        public String checkCode() { return checkCode; }

        public boolean empty() {
            return blank(invoiceCode) && blank(invoiceNo) && amount == null && blank(invoiceDate);
        }

        private static boolean blank(String value) { return value == null || Java8Compat.isBlank(value); }
    }

    /** 发票明细及查验结果。 */
    final class InvoiceDetail {
        private final String invoiceDetailId;
        private final String invoiceType;
        private final String invoiceCode;
        private final String invoiceNo;
        private final String taxRate;
        private final String invoiceDate;
        private final BigDecimal amount;
        private final BigDecimal taxAmount;
        private final BigDecimal netAmount;
        private final String checkCode;
        private final String verifyStatus;
        private final String verifyMessage;
        private final String verifiedAt;

        public InvoiceDetail(String invoiceDetailId, String invoiceType, String invoiceCode, String invoiceNo, String taxRate,
                             String invoiceDate, BigDecimal amount, BigDecimal taxAmount, BigDecimal netAmount,
                             String checkCode, String verifyStatus, String verifyMessage, String verifiedAt) {
            this.invoiceDetailId = invoiceDetailId;
            this.invoiceType = invoiceType;
            this.invoiceCode = invoiceCode;
            this.invoiceNo = invoiceNo;
            this.taxRate = taxRate;
            this.invoiceDate = invoiceDate;
            this.amount = amount;
            this.taxAmount = taxAmount;
            this.netAmount = netAmount;
            this.checkCode = checkCode;
            this.verifyStatus = verifyStatus;
            this.verifyMessage = verifyMessage;
            this.verifiedAt = verifiedAt;
        }

        public String invoiceDetailId() { return invoiceDetailId; }

        public String invoiceType() { return invoiceType; }

        public String invoiceCode() { return invoiceCode; }

        public String invoiceNo() { return invoiceNo; }

        public String taxRate() { return taxRate; }

        public String invoiceDate() { return invoiceDate; }

        public BigDecimal amount() { return amount; }

        public BigDecimal taxAmount() { return taxAmount; }

        public BigDecimal netAmount() { return netAmount; }

        public String checkCode() { return checkCode; }

        public String verifyStatus() { return verifyStatus; }

        public String verifyMessage() { return verifyMessage; }

        public String verifiedAt() { return verifiedAt; }

        public boolean passed() { return "PASSED".equals(verifyStatus); }
    }

    List<InvoiceDetail> byDocument(String organizationId, String type, String documentId);

    List<JsonNode> detailsJson(String organizationId, String type, String documentId);

    InvoiceDetail findByDocumentAndInvoiceNo(String organizationId, String type, String documentId, String invoiceNo);

    InvoiceDetail findPassedByInvoiceNo(String organizationId, String invoiceNo, String documentId);

    void upsertVerification(String organizationId, String type, String documentId,
                            InvoiceRow row, String verifyStatus, String verifyMessage);

    void syncAfterSave(String organizationId, String type, String documentId, JsonNode invoiceRows);

    void deleteByDocument(String organizationId, String type, String documentId);

    void assertVerified(String organizationId, String type, String documentId, JsonNode invoiceRows);

    /** 发票号码若已被其他处于审批中或审批完成的单据使用，返回冲突提示；否则返回 null。 */
    String activeWorkflowConflict(String organizationId, String invoiceNo, String documentId);

    /** 校验单据内发票号码不重复，且未与审批中或审批完成的其他单据冲突。 */
    void assertInvoiceNumbersAvailable(String organizationId, String documentId, JsonNode invoiceRows);

    /** 从请求/表单行解析发票字段。 */
    static InvoiceRow row(JsonNode node) {
        return new InvoiceRow(
                text(node, "invoiceType", "invoice_type"),
                text(node, "invoiceCode", "invoice_code", "fpdm"),
                normalizeInvoiceNo(text(node, "invoiceNo", "invoice_no", "fphm")),
                text(node, "taxRate", "tax_rate", "rate"),
                normalizeDate(text(node, "invoiceDate", "invoice_date", "kprq")),
                decimal(node, "amount", "grossAmount"),
                decimal(node, "taxAmount", "tax_amount", "tax"),
                decimal(node, "netAmount", "net_amount", "amountExcludingTax"),
                text(node, "checkCode", "check_code", "jym"));
    }

    /** 查验结果是否仍然对应当前发票字段；任一关键字段变化都需要重新查验。 */
    static boolean sameInvoice(InvoiceDetail detail, InvoiceRow row) {
        return Objects.equals(detail.invoiceType(), row.invoiceType())
                && Objects.equals(detail.invoiceCode(), row.invoiceCode())
                && Objects.equals(detail.taxRate(), row.taxRate())
                && Objects.equals(detail.invoiceDate(), row.invoiceDate())
                && Objects.equals(detail.checkCode(), row.checkCode())
                && decimalEquals(detail.amount(), row.amount())
                && decimalEquals(detail.taxAmount(), row.taxAmount())
                && decimalEquals(detail.netAmount(), row.netAmount());
    }

    static String normalizeInvoiceNo(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    static String normalizeDate(String value) {
        if (value == null || Java8Compat.isBlank(value)) return "";
        String raw = value.trim().replace('/', '-').replace('.', '-');
        if (Pattern.matches("\\d{8}", raw)) {
            try {
                return LocalDate.parse(raw, COMPACT_DATE).format(DASHED_DATE);
            } catch (DateTimeParseException ignored) {
                return raw;
            }
        }
        try {
            return LocalDate.parse(raw, DASHED_DATE).format(DASHED_DATE);
        } catch (DateTimeParseException ignored) {
            return raw;
        }
    }

    static boolean decimalEquals(BigDecimal left, BigDecimal right) {
        if (left == null || right == null) return left == null && right == null;
        return left.compareTo(right) == 0;
    }

    static String text(JsonNode node, String... fields) {
        if (node == null) return "";
        for (String field : fields) {
            JsonNode value = node.get(field);
            if (value != null && !value.isNull()) {
                String text = value.asText("").trim();
                if (!Java8Compat.isBlank(text)) return text;
            }
        }
        return "";
    }

    static BigDecimal decimal(JsonNode node, String... fields) {
        if (node == null) return null;
        for (String field : fields) {
            JsonNode value = node.get(field);
            if (value == null || value.isNull()) continue;
            String text = value.asText("").replace(",", "").replace("%", "").trim();
            if (Java8Compat.isBlank(text)) continue;
            try {
                return new BigDecimal(text);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
