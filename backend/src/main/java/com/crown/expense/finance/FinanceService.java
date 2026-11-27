package com.crown.expense.finance;

import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.document.DocumentService;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class FinanceService {
    private final JdbcTemplate jdbc;
    private final Jsons jsons;
    private final DocumentService documents;
    private final U9VoucherGateway u9;

    public FinanceService(JdbcTemplate jdbc, Jsons jsons, DocumentService documents, U9VoucherGateway u9) {
        this.jdbc = jdbc;
        this.jsons = jsons;
        this.documents = documents;
        this.u9 = u9;
    }

    public List<JsonNode> vouchers(Actor actor) {
        return jdbc.query("SELECT voucher_id,push_status,voucher_json,pushed_at FROM feikong_voucher WHERE organization_id=? ORDER BY created_at DESC",
                (rs, index) -> {
                    ObjectNode row = jsons.object(jsons.parse(rs.getString("voucher_json")));
                    row.put("id", rs.getString("voucher_id")); row.put("status", statusLabel(rs.getString("push_status")));
                    row.put("pushStatus", rs.getString("push_status"));
                    if (rs.getTimestamp("pushed_at") != null) row.put("pushTime", rs.getTimestamp("pushed_at").toLocalDateTime().toString().replace('T', ' '));
                    return row;
                }, actor.organizationId());
    }

    public JsonNode preview(String type, String id, Actor actor) {
        documents.table(type);
        List<String> rows = jdbc.query("SELECT voucher_json FROM feikong_voucher WHERE organization_id=? AND document_type=? AND document_id=?",
                (rs, index) -> rs.getString(1), actor.organizationId(), type, id);
        if (rows.isEmpty()) throw ApiException.notFound("该单据尚未生成凭证");
        return jsons.parse(rows.get(0));
    }

    @Transactional
    public JsonNode push(String id, Actor actor) {
        List<VoucherRow> rows = jdbc.query("SELECT voucher_id,push_status,voucher_json FROM feikong_voucher WHERE organization_id=? AND (voucher_id=? OR document_no=?) LIMIT 1",
                (rs, index) -> new VoucherRow(rs.getString("voucher_id"), rs.getString("push_status"), jsons.parse(rs.getString("voucher_json"))), actor.organizationId(), id, id);
        if (rows.isEmpty()) throw ApiException.notFound("凭证不存在");
        VoucherRow row = rows.get(0);
        if ("PUSHED".equals(row.status())) throw ApiException.conflict("凭证已推送");
        JsonNode response = u9.push(row.payload());
        jdbc.update("UPDATE feikong_voucher SET push_status='PUSHED',push_response_json=?,pushed_at=CURRENT_TIMESTAMP(3) WHERE voucher_id=?",
                response == null ? null : jsons.write(response), row.id());
        ObjectNode result = jsons.object(response); result.put("voucherId", row.id()); result.put("pushStatus", "PUSHED");
        return result;
    }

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
            Integer claims = normalized.isBlank() ? 0 : jdbc.queryForObject("SELECT COUNT(*) FROM feikong_invoice_claim WHERE organization_id=? AND UPPER(invoice_no)=? AND document_id<>?",
                    Integer.class, actor.organizationId(), normalized, documentId);
            boolean duplicateClaim = claims != null && claims > 0;
            boolean valid = !invoiceNo.isBlank() && !duplicateInRequest && !duplicateClaim;
            ObjectNode result = jsons.mapper().createObjectNode(); result.put("invoiceNo", invoiceNo); result.put("valid", valid);
            result.put("message", valid ? "验真通过" : duplicateInRequest || duplicateClaim ? "该发票已重复报销" : "发票号码不能为空");
            results.add(result); allValid &= valid;
        }
        ObjectNode result = jsons.mapper().createObjectNode(); result.put("valid", allValid); result.set("results", jsons.mapper().valueToTree(results));
        result.put("message", allValid ? "发票验真通过" : "存在重复或无效发票"); return result;
    }

    @Transactional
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
            Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM feikong_invoice_claim WHERE organization_id=? AND UPPER(invoice_no)=? AND document_id<>?",
                    Integer.class, actor.organizationId(), invoiceNo.toUpperCase(), documentId);
            if (count != null && count > 0) throw ApiException.conflict("发票已被其他单据使用：" + invoiceNo);
        }
        jdbc.update("DELETE FROM feikong_invoice_claim WHERE organization_id=? AND document_type=? AND document_id=?", actor.organizationId(), type, documentId);
        inserted.clear();
        for (JsonNode invoice : rows) {
            String invoiceNo = jsons.text(invoice, "invoiceNo", "").trim();
            if (invoiceNo.isBlank() || !inserted.add(invoiceNo.toUpperCase())) continue;
            jdbc.update("INSERT INTO feikong_invoice_claim(organization_id,invoice_no,document_type,document_id,invoice_json) VALUES(?,?,?,?,CAST(? AS JSON))",
                    actor.organizationId(), invoiceNo, type, documentId, jsons.write(invoice));
        }
    }

    @Transactional
    public void releaseInvoices(String type, String documentId, Actor actor) {
        jdbc.update("DELETE FROM feikong_invoice_claim WHERE organization_id=? AND document_type=? AND document_id=?",
                actor.organizationId(), type, documentId);
    }

    @Transactional
    public JsonNode saveGeneratedVoucher(String type, String documentId, JsonNode voucher) {
        JsonNode document = documents.findRaw(type, documentId);
        String organizationId = document.path("organizationId").asText("1");
        List<String> existing = jdbc.query("SELECT voucher_id FROM feikong_voucher WHERE organization_id=? AND document_type=? AND document_id=?",
                (rs, index) -> rs.getString(1), organizationId, type, documentId);
        String id = existing.isEmpty() ? jsons.text(voucher, "id", UUID.randomUUID().toString()) : existing.get(0);
        ObjectNode body = jsons.object(voucher); body.put("id", id); body.put("documentType", type); body.put("documentId", documentId);
        body.put("documentNo", document.path("documentNo").asText());
        jdbc.update("INSERT INTO feikong_voucher(voucher_id,organization_id,document_type,document_id,document_no,push_status,voucher_json) VALUES(?,?,?,?,?, 'GENERATED',CAST(? AS JSON)) " +
                        "ON DUPLICATE KEY UPDATE document_no=VALUES(document_no),voucher_json=VALUES(voucher_json),push_status=IF(push_status='PUSHED',push_status,'GENERATED')",
                id, organizationId, type, documentId, document.path("documentNo").asText(), jsons.write(body));
        return body;
    }

    private String statusLabel(String status) {
        return switch (status) {
            case "PUSHED" -> "已推送";
            case "FAILED" -> "推送失败";
            case "GENERATED", "PENDING" -> "已生成";
            default -> status;
        };
    }

    private record VoucherRow(String id, String status, JsonNode payload) { }
}
