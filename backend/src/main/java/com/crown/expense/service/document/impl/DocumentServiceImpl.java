/**
 * 业务服务实现：执行业务规则，并通过 Mapper 访问数据。
 */
package com.crown.expense.service.document.impl;

import com.crown.expense.dao.document.DocumentMapper;
import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.common.PageResult;
import com.crown.expense.service.config.ConfigService;
import com.crown.expense.security.Actor;
import com.crown.expense.service.document.DocumentService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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
public class DocumentServiceImpl implements DocumentService {
    private static final Logger log = LoggerFactory.getLogger(DocumentServiceImpl.class);
    private static final Map<String, String> TABLES = Map.of(
            "REIMBURSEMENT", "feikong_reimbursement_doc",
            "PREAPPROVAL", "feikong_preapproval_doc",
            "ADVANCE", "feikong_advance_doc",
            "LOAN", "feikong_loan_doc");
    private static final Map<String, String> PREFIXES = Map.of("REIMBURSEMENT", "BX", "PREAPPROVAL", "SQP", "ADVANCE", "YF", "LOAN", "JZ");
    private static final Map<String, String> TYPE_NAMES = Map.of("REIMBURSEMENT", "报销单", "PREAPPROVAL", "事前审批单", "ADVANCE", "预付款单", "LOAN", "借支单");

    private final DocumentMapper mapper;
    private final Jsons jsons;
    private final ConfigService configs;

    public DocumentServiceImpl(DocumentMapper mapper, Jsons jsons, ConfigService configs) {
        this.mapper = mapper;
        this.jsons = jsons;
        this.configs = configs;
    }

    /** 执行业务处理；关键参数：type。 */
    @Override
    public String table(String type) {
        String table = TABLES.get(type == null ? "" : type.toUpperCase());
        if (table == null) throw ApiException.badRequest("不支持的单据类型");
        return table;
    }

    /** 查询数据；关键参数：type、actor。 */
    @Override
    public List<JsonNode> list(String type, Actor actor) {
        String normalizedType = type == null || type.isBlank() ? null : type.toUpperCase();
        if (normalizedType != null) table(normalizedType);
        return mapper.listDocuments(actor.organizationId(), actor.id(), normalizedType).stream().map(this::row).toList();
    }

    /** 按页查询当前用户的单据；页码从 1 开始，每页最多 100 条。 */
    @Override
    public PageResult<JsonNode> page(int pageNum, int pageSize, String type, Actor actor) {
        int safePageNum = Math.max(1, pageNum);
        int safePageSize = Math.min(100, Math.max(1, pageSize));
        String normalizedType = type == null || type.isBlank() ? null : type.toUpperCase();
        if (normalizedType != null) table(normalizedType);
        long total = mapper.countDocuments(actor.organizationId(), actor.id(), normalizedType);
        long offset = (long) (safePageNum - 1) * safePageSize;
        List<JsonNode> rows = mapper.pageDocuments(actor.organizationId(), actor.id(), normalizedType, safePageSize, offset)
                .stream().map(this::row).toList();
        return new PageResult<>(safePageNum, safePageSize, total, rows);
    }

    /** 执行业务处理；关键参数：type、actor。 */
    @Override
    public List<JsonNode> allByType(String type, Actor actor) {
        String table = table(type);
        return mapper.allByType(table, actor.organizationId()).stream().map(row -> row(row, type)).toList();
    }

    /** 查询数据；关键参数：type、id、actor。 */
    @Override
    public JsonNode get(String type, String id, Actor actor) {
        String table = table(type);
        Map<String, Object> record = mapper.findById(table, id);
        JsonNode doc = record == null ? null : row(record, type);
        if (doc == null) throw ApiException.notFound("单据不存在");
        if (!actor.organizationId().equals(doc.path("organizationId").asText()) ||
                (!actor.id().equals(doc.path("applicantId").asText()) && !hasActiveTask(type, id, actor.id(), actor.organizationId()))) {
            throw new ApiException(org.springframework.http.HttpStatus.FORBIDDEN, "无权查看此单据");
        }
        List<JsonNode> logs = mapper.approvalHistory(actor.organizationId(), type, id).stream().map(this::historyRow).toList();
        ObjectNode detail = jsons.mapper().createObjectNode(); detail.set("document", doc); detail.set("formData", doc.path("formData")); detail.set("history", jsons.mapper().valueToTree(logs));
        return detail;
    }

    @Transactional
    /** 创建或保存数据；关键参数：type、payload、actor。 */
    @Override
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
        mapper.insertDocument(table, id, actor.organizationId(), documentNo, formId, businessTypeId, formVersion,
                documentTypeName, summary, accountSet, actor.id(), actor.name(), jsons.text(formData, "department", null), amount, jsons.write(formData));
        return findRaw(type, id);
    }

    @Transactional
    /** 更新数据；关键参数：type、id、payload、actor。 */
    @Override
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
        mapper.updateDocument(table, formId, jsons.text(payload, "businessTypeId", formId), formVersion,
                jsons.text(formData, "businessTypeName", existing.path("documentTypeName").asText(TYPE_NAMES.get(type))), summary,
                jsons.text(payload, "accountSetCode", existing.path("accountSetCode").asText()), jsons.text(formData, "department", null),
                amountFor(formId, formData), jsons.write(formData), id);
        return findRaw(type, id);
    }

    @Transactional
    /** 删除数据；关键参数：type、id、actor。 */
    @Override
    public void delete(String type, String id, Actor actor) {
        String table = table(type); JsonNode existing = findRaw(type, id); assertOwner(existing, actor);
        if (!"DRAFT".equals(existing.path("status").asText())) throw ApiException.conflict("只有草稿可以删除");
        mapper.softDelete(table, id);
        mapper.deleteInvoiceClaims(actor.organizationId(), type, id);
    }

    @Transactional
    /** 提交业务数据；关键参数：type、id、actor。 */
    @Override
    public JsonNode submit(String type, String id, Actor actor) {
        String table = table(type); JsonNode existing = findRaw(type, id); assertOwner(existing, actor);
        String status = existing.path("status").asText();
        if (!List.of("DRAFT", "RETURNED").contains(status)) throw ApiException.conflict("当前状态不能提交");
        JsonNode form = configs.form(existing.path("formId").asText(), existing.path("formVersionId").asLong(1));
        validateRequiredFields(form, existing.path("formData"));
        validatePreapprovalAndBudget(existing);
        mapper.markSubmitted(table, id);
        log.info("单据提交 type={} documentNo={} id={} actor={}", type, existing.path("documentNo").asText(), id, actor.id());
        return findRaw(type, id);
    }

    @Transactional
    /** 执行业务处理；关键参数：type、id、payload、actor。 */
    @Override
    public JsonNode requestChange(String type, String id, JsonNode payload, Actor actor) {
        if (!"PREAPPROVAL".equals(type)) throw ApiException.badRequest("当前仅支持事前审批单变更");
        JsonNode existing = findRaw(type, id); assertOwner(existing, actor);
        if (!List.of("APPROVED", "EFFECTIVE", "CHANGED").contains(existing.path("status").asText())) throw ApiException.conflict("只有已生效的事前审批单可以发起变更");
        String reason = jsons.text(payload, "changeReason", "").trim();
        if (reason.isBlank()) throw ApiException.badRequest("变更说明不能为空");
        mapper.markChangePending(reason, id);
        mapper.insertChange(UUID.randomUUID().toString(), type, id, jsons.write(payload), reason, actor.id());
        mapper.updateSubmittedAt(id);
        return findRaw(type, id);
    }

    /** 执行业务处理；关键参数：type、id。 */
    @Override
    public JsonNode latestPendingChange(String type, String id) {
        Map<String, Object> change = mapper.latestPendingChange(type, id);
        return change == null ? null : jsons.parse(String.valueOf(value(change, "proposedJson", "proposed_json")));
    }

    @Transactional
    /** 执行业务处理；关键参数：type、id、approved。 */
    @Override
    public void resolvePendingChange(String type, String id, boolean approved) {
        Map<String, Object> pendingChange = mapper.latestPendingChange(type, id);
        if (pendingChange == null) return;
        String changeId = String.valueOf(value(pendingChange, "changeId", "change_id"));
        String proposedJson = String.valueOf(value(pendingChange, "proposedJson", "proposed_json"));
        if (approved) {
            JsonNode change = jsons.parse(proposedJson);
            JsonNode formData = change.path("formData");
            String formId = jsons.text(change, "formId", type);
            mapper.updateChangeApproved(formId, jsons.text(change, "businessTypeId", formId), jsons.number(change, "formVersionId", 1),
                    jsons.text(formData, "businessTypeName", TYPE_NAMES.get(type)), jsons.text(change, "summary", ""),
                    jsons.text(change, "accountSetCode", ""), jsons.text(formData, "department", null), amountFor(formId, formData), jsons.write(formData), id);
        } else {
            mapper.updateChangeReturned(id);
        }
        mapper.resolveChange(approved ? "APPROVED" : "RETURNED", changeId);
    }

    /** 执行业务处理；关键参数：actor。 */
    @Override
    public List<JsonNode> preapprovalOptions(Actor actor) {
        return mapper.preapprovalOptions(actor.organizationId()).stream().map(row -> row(row, "PREAPPROVAL")).toList();
    }

    /** 执行业务处理；关键参数：actor。 */
    @Override
    public List<JsonNode> projectLedger(Actor actor) {
        List<Map<String, Object>> reimbursementRows = mapper.projectReimbursements(actor.organizationId());
        return mapper.preapprovalOptions(actor.organizationId()).stream().map(record -> {
                    JsonNode doc = row(record, "PREAPPROVAL"); JsonNode form = doc.path("formData"); ObjectNode item = jsons.object(doc);
                    String documentNo = doc.path("documentNo").asText();
                    BigDecimal reimbursed = reimbursementRows.stream()
                            .filter(expense -> documentNo.equals(jsons.parse(stringValue(value(expense, "formData", "form_data"))).path("sourcePreapprovalId").asText()))
                            .map(expense -> new BigDecimal(value(expense, "totalAmount", "total_amount").toString())).reduce(BigDecimal.ZERO, BigDecimal::add);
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
                    return (JsonNode) item;
                }).toList();
    }

    /** 查询数据；关键参数：type、id。 */
    @Override
    public JsonNode findRaw(String type, String id) {
        String table = table(type);
        Map<String, Object> record = mapper.findById(table, id);
        JsonNode doc = record == null ? null : row(record, type);
        if (doc == null) throw ApiException.notFound("单据不存在");
        return doc;
    }

    /** 查询数据；关键参数：type、documentNo、organizationId。 */
    @Override
    public JsonNode findByDocumentNo(String type, String documentNo, String organizationId) {
        String table = table(type);
        Map<String, Object> record = mapper.findByDocumentNo(table, documentNo, organizationId);
        JsonNode doc = record == null ? null : row(record, type);
        if (doc == null) throw ApiException.notFound("未找到对应单据");
        return doc;
    }

    /** 更新数据；关键参数：type、id、organizationId、status。 */
    @Override
    public void updateApprovalStatus(String type, String id, String organizationId, String status) {
        mapper.updateApprovalStatus(table(type), status, organizationId, id);
    }

    /** 执行业务处理；关键参数：String、record。 */
    private JsonNode row(Map<String, Object> record) {
        return row(record, stringValue(value(record, "documentType", "document_type")));
    }

    /** 执行业务处理；关键参数：String、record、type。 */
    private JsonNode row(Map<String, Object> record, String type) {
        ObjectNode item = jsons.mapper().createObjectNode();
        String id = stringValue(value(record, "documentId", "document_id"));
        item.put("id", id); item.put("documentId", id);
        put(item, "documentNo", value(record, "documentNo", "document_no"));
        put(item, "organizationId", value(record, "organizationId", "organization_id"));
        item.put("documentType", type);
        put(item, "formId", value(record, "formId", "form_id"));
        put(item, "businessTypeId", value(record, "businessTypeId", "business_type_id"));
        Object version = value(record, "formVersionId", "form_version_id");
        item.put("formVersionId", version == null ? 0L : ((Number) version).longValue());
        put(item, "documentTypeName", value(record, "documentTypeName", "document_type_name"));
        put(item, "summary", value(record, "summary", "summary"));
        put(item, "status", value(record, "status", "status"));
        put(item, "accountSetCode", value(record, "accountSetCode", "account_set_code"));
        put(item, "applicantId", value(record, "applicantId", "applicant_id"));
        put(item, "applicantName", value(record, "applicantName", "applicant_name"));
        put(item, "department", value(record, "department", "department"));
        Object amount = value(record, "totalAmount", "total_amount");
        if (amount instanceof BigDecimal decimal) item.put("totalAmount", decimal);
        else if (amount instanceof Number number) item.put("totalAmount", new BigDecimal(number.toString()));
        else item.putNull("totalAmount");
        Object changeRequest = value(record, "changeRequest", "change_request");
        item.put("changeRequest", changeRequest != null && (Boolean.parseBoolean(changeRequest.toString()) || "1".equals(changeRequest.toString())));
        put(item, "changeReason", value(record, "changeReason", "change_reason"));
        Object formData = value(record, "formData", "form_data");
        if (formData != null) item.set("formData", jsons.parse(stringValue(formData)));
        Object created = value(record, "createdAt", "created_at");
        Object updated = value(record, "updatedAt", "updated_at");
        item.put("createdAt", formatTimestamp(created)); item.put("updatedAt", formatTimestamp(updated));
        Object submitted = value(record, "submittedAt", "submitted_at");
        if (submitted != null) item.put("submittedAt", formatTimestamp(submitted));
        if (created instanceof java.util.Date date) item.put("createdAtMillis", date.getTime());
        return item;
    }

    /** 执行业务处理；关键参数：String、record。 */
    private JsonNode historyRow(Map<String, Object> record) {
        ObjectNode log = jsons.mapper().createObjectNode();
        put(log, "nodeCode", value(record, "nodeName", "node_name"));
        put(log, "actorId", value(record, "actorId", "actor_id"));
        put(log, "actorName", value(record, "actorName", "actor_name"));
        put(log, "actionCode", value(record, "actionCode", "action_code"));
        put(log, "actionName", value(record, "actionLabel", "action_label"));
        put(log, "opinion", value(record, "opinion", "opinion"));
        put(log, "createdAt", formatTimestamp(value(record, "createdAt", "created_at"), "yyyy-MM-dd HH:mm"));
        return log;
    }

    /** 执行业务处理；关键参数：String、map、camel、snake。 */
    private Object value(Map<String, Object> map, String camel, String snake) {
        Object result = map.get(camel);
        return result != null || map.containsKey(camel) ? result : map.get(snake);
    }

    /** 执行业务处理；关键参数：value。 */
    private String stringValue(Object value) {
        if (value instanceof byte[] bytes) return new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
        return value == null ? null : value.toString();
    }

    /** 执行业务处理；关键参数：node、field、value。 */
    private void put(ObjectNode node, String field, Object value) { node.put(field, value == null ? null : stringValue(value)); }

    /** 执行业务处理；关键参数：value。 */
    private String formatTimestamp(Object value) {
        return formatTimestamp(value, "yyyy-MM-dd HH:mm:ss");
    }

    /** 执行业务处理；关键参数：value、pattern。 */
    private String formatTimestamp(Object value, String pattern) {
        if (value == null) return null;
        LocalDateTime dateTime = value instanceof java.sql.Timestamp timestamp ? timestamp.toLocalDateTime()
                : value instanceof LocalDateTime localDateTime ? localDateTime
                : value instanceof java.util.Date date ? LocalDateTime.ofInstant(date.toInstant(), java.time.ZoneId.systemDefault())
                : LocalDateTime.parse(value.toString().replace(' ', 'T'));
        return dateTime.format(DateTimeFormatter.ofPattern(pattern));
    }

    /** 执行业务处理；关键参数：type、id、userId、organizationId。 */
    private boolean hasActiveTask(String type, String id, String userId, String organizationId) {
        Integer count = mapper.countActiveTasks(organizationId, type, id, userId);
        return count != null && count > 0;
    }

    /** 执行业务处理；关键参数：document、actor。 */
    private void assertOwner(JsonNode document, Actor actor) {
        if (!actor.organizationId().equals(document.path("organizationId").asText()) || !actor.id().equals(document.path("applicantId").asText()))
            throw new ApiException(org.springframework.http.HttpStatus.FORBIDDEN, "仅申请人可以修改此单据");
    }

    /** 执行业务处理；关键参数：type。 */
    private String nextDocumentNo(String type) {
        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        mapper.nextSequence(type, month);
        Long value = mapper.lastInsertId();
        return PREFIXES.get(type) + "-" + month + "-" + String.format("%06d", value == null ? 1 : value);
    }

    /** 执行业务处理；关键参数：formData。 */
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

    /** 执行业务处理；关键参数：formId、formData。 */
    private BigDecimal amountFor(String formId, JsonNode formData) {
        if (invoiceCheckEnabled(formId)) {
            JsonNode rows = invoiceRows(formData);
            BigDecimal sum = BigDecimal.ZERO;
            if (rows.isArray()) for (JsonNode row : rows) sum = sum.add(jsons.decimal(row, "amount", BigDecimal.ZERO));
            return sum;
        }
        return extractAmount(formData);
    }

    /** 执行业务处理；关键参数：formId。 */
    private boolean invoiceCheckEnabled(String formId) {
        JsonNode node = findConfigNode(configs.catalog(true), formId);
        return node != null && node.path("other").path("needInvoice").asBoolean(false);
    }

    /** 执行业务处理；关键参数：formData。 */
    private JsonNode invoiceRows(JsonNode formData) {
        JsonNode rows = formData.path("expenseItems");
        return rows.isArray() ? rows : formData.path("invoiceItems");
    }

    /** 执行业务处理；关键参数：form、formData。 */
    private void validateRequiredFields(JsonNode form, JsonNode formData) {
        Set<String> checked = new HashSet<>();
        validateRequiredFields(form.path("schema").path("fields"), formData, checked);
        JsonNode groups = form.path("groups");
        if (groups.isArray()) for (JsonNode group : groups) validateRequiredFields(group.path("fields"), formData, checked);
    }

    /** 执行业务处理；关键参数：fields、formData、checked。 */
    private void validateRequiredFields(JsonNode fields, JsonNode formData, Set<String> checked) {
        if (fields.isArray()) return;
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

    /** 查询数据；关键参数：nodes、id。 */
    private JsonNode findConfigNode(JsonNode nodes, String id) {
        if (!nodes.isArray()) return null;
        for (JsonNode node : nodes) {
            if (id.equals(node.path("id").asText()) || id.equals(node.path("formId").asText())) return node;
            JsonNode child = findConfigNode(node.path("children"), id);
            if (child != null) return child;
        }
        return null;
    }

    /** 执行业务处理；关键参数：status、remaining。 */
    private String projectStatus(String status, BigDecimal remaining) {
        if ("CHANGE_PENDING".equals(status)) return "补充审批中";
        return remaining.signum() > 0 ? "进行中" : "已完成";
    }

    /** 执行业务处理；关键参数：document、formData、label、fallbackKey。 */
    private String configuredText(JsonNode document, JsonNode formData, String label, String fallbackKey) {
        JsonNode value = valueForConfiguredLabel(document, formData, label);
        return value == null || value.isNull() || value.asText().isBlank() ? jsons.text(formData, fallbackKey, "—") : value.asText();
    }

    /** 执行业务处理；关键参数：document、formData、label、fallbackKey、fallback。 */
    private BigDecimal configuredAmount(JsonNode document, JsonNode formData, String label, String fallbackKey, BigDecimal fallback) {
        JsonNode value = valueForConfiguredLabel(document, formData, label);
        if (value != null && !value.isNull()) {
            try { return new BigDecimal(value.asText().replace(",", "")); }
            catch (NumberFormatException ignored) { /* Use the persisted project budget below. */ }
        }
        return jsons.decimal(formData, fallbackKey, fallback);
    }

    /** 执行业务处理；关键参数：document、formData、label。 */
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

    /** 执行业务处理；关键参数：document。 */
    private void validatePreapprovalAndBudget(JsonNode document) {
        String formId = document.path("formId").asText();
        JsonNode config = findConfigNode(configs.catalog(true), formId);
        JsonNode other = config == null ? jsons.mapper().createObjectNode() : config.path("other");
        if (!other.path("requirePreapproval").asBoolean(false)) return;

        String preapprovalNo = jsons.text(document.path("formData"), "sourcePreapprovalId", "");
        if (preapprovalNo.isBlank()) throw ApiException.badRequest("请选择已生效的关联事前审批单");
        JsonNode source = findByDocumentNo("PREAPPROVAL", preapprovalNo, document.path("organizationId").asText("1"));
        JsonNode allowedTypes = other.path("preapprovalFormIds");
        String sourceFormId = source.path("formId").asText();
        boolean allowed = false;
        if (allowedTypes.isArray()) {
            for (JsonNode allowedType : allowedTypes) {
                if (sourceFormId.equals(allowedType.asText())) {
                    allowed = true;
                    break;
                }
            }
        }
        if (!allowed) throw ApiException.badRequest("关联的事前审批类型不符合当前表单配置");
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
