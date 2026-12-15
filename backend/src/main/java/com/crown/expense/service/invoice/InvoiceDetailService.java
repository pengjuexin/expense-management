/**
 * 发票明细业务接口：维护发票与申请单的关联、查验结果和提交前校验。
 */
package com.crown.expense.service.invoice;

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
    record InvoiceRow(String invoiceType, String invoiceCode, String invoiceNo, String taxRate, String invoiceDate,
                      BigDecimal amount, BigDecimal taxAmount, BigDecimal netAmount, String checkCode) {
        public boolean empty() {
            return blank(invoiceCode) && blank(invoiceNo) && amount == null && blank(invoiceDate);
        }

        private static boolean blank(String value) { return value == null || value.isBlank(); }
    }

    /** 发票明细及查验结果。 */
    record InvoiceDetail(String invoiceDetailId, String invoiceType, String invoiceCode, String invoiceNo, String taxRate,
                         String invoiceDate, BigDecimal amount, BigDecimal taxAmount, BigDecimal netAmount,
                         String checkCode, String verifyStatus, String verifyMessage, String verifiedAt) {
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
        if (value == null || value.isBlank()) return "";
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

    private static boolean decimalEquals(BigDecimal left, BigDecimal right) {
        if (left == null || right == null) return left == null && right == null;
        return left.compareTo(right) == 0;
    }

    private static String text(JsonNode node, String... fields) {
        if (node == null) return "";
        for (String field : fields) {
            JsonNode value = node.get(field);
            if (value != null && !value.isNull()) {
                String text = value.asText("").trim();
                if (!text.isBlank()) return text;
            }
        }
        return "";
    }

    private static BigDecimal decimal(JsonNode node, String... fields) {
        if (node == null) return null;
        for (String field : fields) {
            JsonNode value = node.get(field);
            if (value == null || value.isNull()) continue;
            String text = value.asText("").replace(",", "").replace("%", "").trim();
            if (text.isBlank()) continue;
            try {
                return new BigDecimal(text);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
