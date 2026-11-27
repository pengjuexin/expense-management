package com.crown.expense.document;

import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.config.ConfigService;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class DocumentService {
    private static final Map<String, String> TABLES = Map.of(
            "REIMBURSEMENT", "feikong_reimbursement_doc",
            "PREAPPROVAL", "feikong_preapproval_doc",
            "ADVANCE", "feikong_advance_doc",
            "LOAN", "feikong_loan_doc");
    private static final Map<String, String> PREFIXES = Map.of("REIMBURSEMENT", "BX", "PREAPPROVAL", "SQP", "ADVANCE", "YF", "LOAN", "JZ");
    private static final Map<String, String> TYPE_NAMES = Map.of("REIMBURSEMENT", "报销单", "PREAPPROVAL", "事前审批单", "ADVANCE", "预付款单", "LOAN", "借支单");

    private final JdbcTemplate jdbc;
    private final Jsons jsons;
    private final ConfigService configs;

    public DocumentService(JdbcTemplate jdbc, Jsons jsons, ConfigService configs) {
        this.jdbc = jdbc;
        this.jsons = jsons;
        this.configs = configs;
    }

    public String table(String type) {
        String table = TABLES.get(type == null ? "" : type.toUpperCase());
        if (table == null) throw ApiException.badRequest("不支持的单据类型");
        return table;
    }

    public List<JsonNode> list(String type, Actor actor) {
        StringBuilder sql = new StringBuilder("SELECT * FROM v_doc_index WHERE organization_id=? AND applicant_id=?");
        List<Object> args = new ArrayList<>(); args.add(actor.organizationId()); args.add(actor.id());
        if (type != null && !type.isBlank()) { table(type); sql.append(" AND document_type=?"); args.add(type.toUpperCase()); }
        sql.append(" ORDER BY created_at DESC");
        return jdbc.query(sql.toString(), (rs, index) -> row(rs), args.toArray());
    }

    public List<JsonNode> allByType(String type, Actor actor) {
        String table = table(type);
        return jdbc.query("SELECT * FROM " + table + " WHERE organization_id=? AND deleted=0 ORDER BY created_at DESC", (rs, index) -> row(rs, type), actor.organizationId());
    }

    public JsonNode get(String type, String id, Actor actor) {
        String table = table(type);
        JsonNode doc = jdbc.query("SELECT * FROM " + table + " WHERE document_id=? AND deleted=0", rs -> rs.next() ? row(rs, type) : null, id);
        if (doc == null) throw ApiException.notFound("单据不存在");
        if (!actor.organizationId().equals(doc.path("organizationId").asText()) ||
                (!actor.id().equals(doc.path("applicantId").asText()) && !hasActiveTask(type, id, actor.id(), actor.organizationId()))) {
            throw new ApiException(org.springframework.http.HttpStatus.FORBIDDEN, "无权查看此单据");
        }
        List<JsonNode> logs = jdbc.query("SELECT node_name,actor_id,actor_name,action_code,action_label,opinion,created_at FROM feikong_approval_log WHERE organization_id=? AND document_type=? AND document_id=? ORDER BY created_at,log_id",
                (rs, index) -> {
                    ObjectNode log = jsons.mapper().createObjectNode();
                    log.put("nodeCode", rs.getString("node_name")); log.put("actorId", rs.getString("actor_id")); log.put("actorName", rs.getString("actor_name"));
                    log.put("actionCode", rs.getString("action_code")); log.put("actionName", rs.getString("action_label")); log.put("opinion", rs.getString("opinion"));
                    log.put("createdAt", rs.getTimestamp("created_at").toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")));
                    return log;
                }, actor.organizationId(), type, id);
        ObjectNode detail = jsons.mapper().createObjectNode(); detail.set("document", doc); detail.set("formData", doc.path("formData")); detail.set("history", jsons.mapper().valueToTree(logs));
        return detail;
    }

    @Transactional
    public JsonNode create(String type, JsonNode payload, Actor actor) {
        String table = table(type);
        JsonNode formData = payload.path("formData");
        String id = UUID.randomUUID().toString();
        String formId = jsons.text(payload, "formId", type);
        String businessTypeId = jsons.text(payload, "businessTypeId", formId);
        JsonNode form = configs.form(formId, null);
        long formVersion = jsons.number(payload, "formVersionId", jsons.number(form, "formVersionId", 1));
        String documentNo = nextDocumentNo(type);
        String summary = jsons.text(payload, "summary", jsons.text(formData, "summary", TYPE_NAMES.get(type)));
        String documentTypeName = jsons.text(formData, "businessTypeName", TYPE_NAMES.get(type));
        String accountSet = jsons.text(payload, "accountSetCode", "");
        if (accountSet.isBlank()) throw ApiException.badRequest("账套不能为空");
        BigDecimal amount = amountFor(formId, formData);
        jdbc.update("INSERT INTO " + table + "(document_id,organization_id,document_no,form_id,business_type_id,form_version_id,document_type_name,summary,status,account_set_code,applicant_id,applicant_name,department,total_amount,form_data) " +
                        "VALUES(?,?,?,?,?,?,?,?, 'DRAFT',?,?,?,?,?,CAST(? AS JSON))",
                id, actor.organizationId(), documentNo, formId, businessTypeId, formVersion, documentTypeName, summary, accountSet, actor.id(), actor.name(), jsons.text(formData, "department", null), amount, jsons.write(formData));
        return findRaw(type, id);
    }

    @Transactional
    public JsonNode update(String type, String id, JsonNode payload, Actor actor) {
        String table = table(type);
        JsonNode existing = findRaw(type, id);
        assertOwner(existing, actor);
        String status = existing.path("status").asText();
        if (!List.of("DRAFT", "RETURNED").contains(status)) throw ApiException.conflict("当前状态不允许编辑");
        JsonNode formData = payload.path("formData");
        String formId = jsons.text(payload, "formId", existing.path("formId").asText());
        JsonNode form = configs.form(formId, null);
        long formVersion = jsons.number(payload, "formVersionId", jsons.number(form, "formVersionId", 1));
        String summary = jsons.text(payload, "summary", jsons.text(formData, "summary", existing.path("summary").asText()));
        jdbc.update("UPDATE " + table + " SET form_id=?,business_type_id=?,form_version_id=?,document_type_name=?,summary=?,account_set_code=?,department=?,total_amount=?,form_data=CAST(? AS JSON),updated_at=CURRENT_TIMESTAMP(3) WHERE document_id=? AND deleted=0",
                formId, jsons.text(payload, "businessTypeId", formId), formVersion,
                jsons.text(formData, "businessTypeName", existing.path("documentTypeName").asText(TYPE_NAMES.get(type))), summary,
                jsons.text(payload, "accountSetCode", existing.path("accountSetCode").asText()), jsons.text(formData, "department", null),
                amountFor(formId, formData), jsons.write(formData), id);
        return findRaw(type, id);
    }

    @Transactional
    public void delete(String type, String id, Actor actor) {
        String table = table(type); JsonNode existing = findRaw(type, id); assertOwner(existing, actor);
        if (!"DRAFT".equals(existing.path("status").asText())) throw ApiException.conflict("只有草稿可以删除");
        jdbc.update("UPDATE " + table + " SET deleted=1,updated_at=CURRENT_TIMESTAMP(3) WHERE document_id=?", id);
        jdbc.update("DELETE FROM feikong_invoice_claim WHERE organization_id=? AND document_type=? AND document_id=?", actor.organizationId(), type, id);
    }

    @Transactional
    public JsonNode submit(String type, String id, Actor actor) {
        String table = table(type); JsonNode existing = findRaw(type, id); assertOwner(existing, actor);
        String status = existing.path("status").asText();
        if (!List.of("DRAFT", "RETURNED").contains(status)) throw ApiException.conflict("当前状态不能提交");
        JsonNode form = configs.form(existing.path("formId").asText(), existing.path("formVersionId").asLong(1));
        validateRequiredFields(form, existing.path("formData"));
        validatePreapprovalAndBudget(existing);
        jdbc.update("UPDATE " + table + " SET status='PENDING_APPROVAL',submitted_at=CURRENT_TIMESTAMP(3),updated_at=CURRENT_TIMESTAMP(3) WHERE document_id=?", id);
        return findRaw(type, id);
    }

    @Transactional
    public JsonNode requestChange(String type, String id, JsonNode payload, Actor actor) {
        if (!"PREAPPROVAL".equals(type)) throw ApiException.badRequest("当前仅支持事前审批单变更");
        JsonNode existing = findRaw(type, id); assertOwner(existing, actor);
        if (!List.of("APPROVED", "EFFECTIVE", "CHANGED").contains(existing.path("status").asText())) throw ApiException.conflict("只有已生效的事前审批单可以发起变更");
        String reason = jsons.text(payload, "changeReason", "").trim();
        if (reason.isBlank()) throw ApiException.badRequest("变更说明不能为空");
        jdbc.update("UPDATE feikong_preapproval_doc SET status='CHANGE_PENDING',change_request=1,change_reason=?,updated_at=CURRENT_TIMESTAMP(3) WHERE document_id=?", reason, id);
        jdbc.update("INSERT INTO feikong_document_change(change_id,document_type,document_id,proposed_json,change_reason,requested_by) VALUES(?,?,?,CAST(? AS JSON),?,?)",
                UUID.randomUUID().toString(), type, id, jsons.write(payload), reason, actor.id());
        jdbc.update("UPDATE feikong_preapproval_doc SET submitted_at=CURRENT_TIMESTAMP(3) WHERE document_id=?", id);
        return findRaw(type, id);
    }

    public JsonNode latestPendingChange(String type, String id) {
        List<String> rows = jdbc.query("SELECT proposed_json FROM feikong_document_change WHERE document_type=? AND document_id=? AND status='PENDING' ORDER BY requested_at DESC LIMIT 1",
                (rs, index) -> rs.getString(1), type, id);
        return rows.isEmpty() ? null : jsons.parse(rows.get(0));
    }

    @Transactional
    public void resolvePendingChange(String type, String id, boolean approved) {
        List<String> rows = jdbc.query("SELECT change_id,proposed_json FROM feikong_document_change WHERE document_type=? AND document_id=? AND status='PENDING' ORDER BY requested_at DESC LIMIT 1",
                (rs, index) -> rs.getString(1) + "\n" + rs.getString(2), type, id);
        if (rows.isEmpty()) return;
        String[] parts = rows.get(0).split("\n", 2);
        if (approved) {
            JsonNode change = jsons.parse(parts[1]);
            JsonNode formData = change.path("formData");
            String formId = jsons.text(change, "formId", type);
            jdbc.update("UPDATE feikong_preapproval_doc SET form_id=?,business_type_id=?,form_version_id=?,document_type_name=?,summary=?,account_set_code=?,department=?,total_amount=?,form_data=CAST(? AS JSON),status='CHANGED',change_request=0,change_reason=NULL,updated_at=CURRENT_TIMESTAMP(3) WHERE document_id=?",
                    formId, jsons.text(change, "businessTypeId", formId), jsons.number(change, "formVersionId", 1),
                    jsons.text(formData, "businessTypeName", TYPE_NAMES.get(type)), jsons.text(change, "summary", ""),
                    jsons.text(change, "accountSetCode", ""), jsons.text(formData, "department", null), amountFor(formId, formData), jsons.write(formData), id);
        } else {
            jdbc.update("UPDATE feikong_preapproval_doc SET status='EFFECTIVE',change_request=0,change_reason=NULL,updated_at=CURRENT_TIMESTAMP(3) WHERE document_id=?", id);
        }
        jdbc.update("UPDATE feikong_document_change SET status=?,resolved_at=CURRENT_TIMESTAMP(3) WHERE change_id=?", approved ? "APPROVED" : "RETURNED", parts[0]);
    }

    public List<JsonNode> preapprovalOptions(Actor actor) {
        return jdbc.query("SELECT * FROM feikong_preapproval_doc WHERE organization_id=? AND deleted=0 AND status IN ('APPROVED','EFFECTIVE','CHANGED','CHANGE_PENDING') ORDER BY submitted_at DESC",
                (rs, index) -> row(rs, "PREAPPROVAL"), actor.organizationId());
    }

    public List<JsonNode> projectLedger(Actor actor) {
        List<JsonNode> reimbursementRows = jdbc.query("SELECT total_amount,form_data FROM feikong_reimbursement_doc WHERE organization_id=? AND deleted=0 AND status IN ('APPROVED','PAID','COMPLETED')",
                (rs, index) -> {
                    ObjectNode row = jsons.mapper().createObjectNode();
                    row.put("totalAmount", rs.getBigDecimal("total_amount"));
                    row.set("formData", jsons.parse(rs.getString("form_data")));
                    return row;
                }, actor.organizationId());
        return jdbc.query("SELECT * FROM feikong_preapproval_doc WHERE organization_id=? AND deleted=0 AND status IN ('APPROVED','EFFECTIVE','CHANGED','CHANGE_PENDING') ORDER BY submitted_at DESC",
                (rs, index) -> {
                    JsonNode doc = row(rs, "PREAPPROVAL"); JsonNode form = doc.path("formData"); ObjectNode item = jsons.object(doc);
                    String documentNo = doc.path("documentNo").asText();
                    BigDecimal reimbursed = reimbursementRows.stream()
                            .filter(expense -> documentNo.equals(expense.path("formData").path("sourcePreapprovalId").asText()))
                            .map(expense -> expense.path("totalAmount").decimalValue()).reduce(BigDecimal.ZERO, BigDecimal::add);
                    BigDecimal budget = doc.path("totalAmount").decimalValue();
                    BigDecimal remaining = budget.subtract(reimbursed).max(BigDecimal.ZERO);
                    item.put("projectName", jsons.text(form, "projectName", jsons.text(form, "summary", doc.path("summary").asText())));
                    item.put("projectType", jsons.text(form, "projectType", doc.path("documentTypeName").asText()));
                    item.put("preapprovalNo", documentNo); item.put("preapprovalTitle", doc.path("documentTypeName").asText());
                    item.put("applicationAmount", budget); item.put("projectAmount", budget); item.put("reimbursedAmount", reimbursed);
                    item.put("availableAmount", remaining);
                    item.put("status", projectStatus(doc.path("status").asText(), remaining));
                    item.put("estimatedTaxInclusiveAmount", configuredAmount(doc, form, "预估含税金额", "estimate", budget));
                    item.put("agreedTaxRate", configuredText(doc, form, "约定税率", "taxRate"));
                    item.put("agreedInvoiceType", configuredText(doc, form, "约定发票类型", "invoiceType"));
                    return item;
                }, actor.organizationId());
    }

    public JsonNode findRaw(String type, String id) {
        String table = table(type);
        JsonNode doc = jdbc.query("SELECT * FROM " + table + " WHERE document_id=? AND deleted=0", rs -> rs.next() ? row(rs, type) : null, id);
        if (doc == null) throw ApiException.notFound("单据不存在");
        return doc;
    }

    public JsonNode findByDocumentNo(String type, String documentNo, String organizationId) {
        String table = table(type);
        JsonNode doc = jdbc.query("SELECT * FROM " + table + " WHERE document_no=? AND organization_id=? AND deleted=0", rs -> rs.next() ? row(rs, type) : null, documentNo, organizationId);
        if (doc == null) throw ApiException.notFound("未找到对应单据");
        return doc;
    }

    private JsonNode row(java.sql.ResultSet rs) throws java.sql.SQLException {
        return row(rs, rs.getString("document_type"));
    }

    private JsonNode row(java.sql.ResultSet rs, String type) throws java.sql.SQLException {
        ObjectNode item = jsons.mapper().createObjectNode();
        item.put("id", rs.getString("document_id")); item.put("documentId", rs.getString("document_id")); item.put("documentNo", rs.getString("document_no"));
        item.put("organizationId", rs.getString("organization_id"));
        item.put("documentType", type); item.put("formId", rs.getString("form_id")); item.put("businessTypeId", rs.getString("business_type_id"));
        item.put("formVersionId", rs.getLong("form_version_id")); item.put("documentTypeName", rs.getString("document_type_name"));
        item.put("summary", rs.getString("summary")); item.put("status", rs.getString("status")); item.put("accountSetCode", rs.getString("account_set_code"));
        item.put("applicantId", rs.getString("applicant_id")); item.put("applicantName", rs.getString("applicant_name")); item.put("department", rs.getString("department"));
        item.put("totalAmount", rs.getBigDecimal("total_amount")); item.put("changeRequest", rs.getBoolean("change_request")); item.put("changeReason", rs.getString("change_reason"));
        item.set("formData", jsons.parse(rs.getString("form_data")));
        item.put("createdAt", format(rs.getTimestamp("created_at")));
        item.put("updatedAt", format(rs.getTimestamp("updated_at")));
        if (rs.getTimestamp("submitted_at") != null) item.put("submittedAt", format(rs.getTimestamp("submitted_at")));
        item.put("createdAtMillis", rs.getTimestamp("created_at").getTime());
        return item;
    }

    private String format(java.sql.Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    private boolean hasActiveTask(String type, String id, String userId, String organizationId) {
        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM feikong_approval_task WHERE organization_id=? AND document_type=? AND document_id=? AND task_status='PENDING' AND assigned_user_id=?",
                Integer.class, organizationId, type, id, userId);
        return count != null && count > 0;
    }

    private void assertOwner(JsonNode document, Actor actor) {
        if (!actor.organizationId().equals(document.path("organizationId").asText()) || !actor.id().equals(document.path("applicantId").asText()))
            throw new ApiException(org.springframework.http.HttpStatus.FORBIDDEN, "仅申请人可以修改此单据");
    }

    private String nextDocumentNo(String type) {
        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        jdbc.update("INSERT INTO feikong_document_sequence(document_type,month_key,sequence_value) VALUES(?,?,LAST_INSERT_ID(1)) ON DUPLICATE KEY UPDATE sequence_value=LAST_INSERT_ID(sequence_value+1)", type, month);
        Long value = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        return PREFIXES.get(type) + "-" + month + "-" + String.format("%06d", value == null ? 1 : value);
    }

    private BigDecimal extractAmount(JsonNode formData) {
        BigDecimal amount = jsons.decimal(formData, "amount", null);
        if (amount == null) amount = jsons.decimal(formData, "totalAmount", null);
        if (amount != null) return amount;
        JsonNode items = formData.path("expenseItems");
        if (!items.isArray()) items = formData.path("invoiceItems");
        BigDecimal sum = BigDecimal.ZERO;
        if (items.isArray()) for (JsonNode row : items) sum = sum.add(jsons.decimal(row, "amount", BigDecimal.ZERO));
        return sum;
    }

    private BigDecimal amountFor(String formId, JsonNode formData) {
        if (invoiceCheckEnabled(formId)) {
            JsonNode rows = invoiceRows(formData);
            BigDecimal sum = BigDecimal.ZERO;
            if (rows.isArray()) for (JsonNode row : rows) sum = sum.add(jsons.decimal(row, "amount", BigDecimal.ZERO));
            return sum;
        }
        return extractAmount(formData);
    }

    private boolean invoiceCheckEnabled(String formId) {
        JsonNode node = findConfigNode(configs.catalog(true), formId);
        return node != null && node.path("other").path("needInvoice").asBoolean(false);
    }

    private JsonNode invoiceRows(JsonNode formData) {
        JsonNode rows = formData.path("expenseItems");
        return rows.isArray() ? rows : formData.path("invoiceItems");
    }

    private void validateRequiredFields(JsonNode form, JsonNode formData) {
        Set<String> checked = new HashSet<>();
        validateRequiredFields(form.path("schema").path("fields"), formData, checked);
        JsonNode groups = form.path("groups");
        if (groups.isArray()) for (JsonNode group : groups) validateRequiredFields(group.path("fields"), formData, checked);
    }

    private void validateRequiredFields(JsonNode fields, JsonNode formData, Set<String> checked) {
        if (!fields.isArray()) return;
        for (JsonNode field : fields) {
            String key = field.path("key").asText("");
            if (key.isBlank() || !field.path("required").asBoolean(false) || !checked.add(key)) continue;
            JsonNode value = formData.path(key);
            boolean empty = value.isMissingNode() || value.isNull() ||
                    (value.isTextual() && value.asText().isBlank()) ||
                    ((value.isArray() || value.isObject()) && value.isEmpty());
            if (empty) throw ApiException.badRequest("请填写" + field.path("label").asText(key));
        }
    }

    private JsonNode findConfigNode(JsonNode nodes, String id) {
        if (!nodes.isArray()) return null;
        for (JsonNode node : nodes) {
            if (id.equals(node.path("id").asText()) || id.equals(node.path("formId").asText())) return node;
            JsonNode child = findConfigNode(node.path("children"), id);
            if (child != null) return child;
        }
        return null;
    }

    private String projectStatus(String status, BigDecimal remaining) {
        if ("CHANGE_PENDING".equals(status)) return "补充审批中";
        return remaining.signum() > 0 ? "进行中" : "已完成";
    }

    private String configuredText(JsonNode document, JsonNode formData, String label, String fallbackKey) {
        JsonNode value = valueForConfiguredLabel(document, formData, label);
        return value == null || value.isNull() || value.asText().isBlank() ? jsons.text(formData, fallbackKey, "—") : value.asText();
    }

    private BigDecimal configuredAmount(JsonNode document, JsonNode formData, String label, String fallbackKey, BigDecimal fallback) {
        JsonNode value = valueForConfiguredLabel(document, formData, label);
        if (value != null && !value.isNull()) {
            try { return new BigDecimal(value.asText().replace(",", "")); }
            catch (NumberFormatException ignored) { /* Use the persisted project budget below. */ }
        }
        return jsons.decimal(formData, fallbackKey, fallback);
    }

    private JsonNode valueForConfiguredLabel(JsonNode document, JsonNode formData, String label) {
        JsonNode form = configs.form(document.path("formId").asText(), document.path("formVersionId").asLong(1));
        List<JsonNode> fields = new ArrayList<>();
        JsonNode schemaFields = form.path("schema").path("fields");
        if (schemaFields.isArray()) schemaFields.forEach(fields::add);
        JsonNode groups = form.path("groups");
        if (groups.isArray()) for (JsonNode group : groups) if (group.path("fields").isArray()) group.path("fields").forEach(fields::add);
        for (JsonNode field : fields) {
            if (label.equals(field.path("label").asText())) {
                JsonNode value = formData.get(field.path("key").asText());
                if (value != null && !value.isNull()) return value;
            }
        }
        return null;
    }

    private void validatePreapprovalAndBudget(JsonNode document) {
        String formId = document.path("formId").asText();
        JsonNode config = findConfigNode(configs.catalog(true), formId);
        JsonNode other = config == null ? jsons.mapper().createObjectNode() : config.path("other");
        if (!other.path("requirePreapproval").asBoolean(false)) return;

        String preapprovalNo = jsons.text(document.path("formData"), "sourcePreapprovalId", "");
        if (preapprovalNo.isBlank()) throw ApiException.badRequest("请选择已生效的关联事前审批单");
        JsonNode source = findByDocumentNo("PREAPPROVAL", preapprovalNo, document.path("organizationId").asText("1"));
        String sourceStatus = source.path("status").asText();
        if ("CHANGE_PENDING".equals(sourceStatus) && other.path("projectBudgetControl").asBoolean(false))
            throw ApiException.conflict("关联立项的补充审批处理中，请待审批通过后再提交本单");
        if (!List.of("EFFECTIVE", "CHANGED", "APPROVED").contains(sourceStatus))
            throw ApiException.badRequest("请选择已生效的关联事前审批单");
        if (!other.path("projectBudgetControl").asBoolean(false)) return;

        BigDecimal limit = source.path("totalAmount").decimalValue();
        if (limit.signum() <= 0) limit = extractAmount(source.path("formData"));
        BigDecimal applied = document.path("totalAmount").decimalValue();
        if (invoiceCheckEnabled(formId)) {
            JsonNode rows = invoiceRows(document.path("formData"));
            if (!rows.isArray() || rows.isEmpty()) throw ApiException.badRequest("请至少添加一条发票校验明细");
            applied = amountFor(formId, document.path("formData"));
        }
        if (limit.signum() <= 0) throw ApiException.conflict("未读取到关联事前审批的立项金额，无法完成预算校验");
        if (applied.subtract(limit).compareTo(new BigDecimal("0.01")) > 0)
            throw ApiException.conflict("申请金额超出立项额度，请先发起立项补充审批");
    }
}
