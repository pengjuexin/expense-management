/**
 * 业务服务实现：执行业务规则，并通过 Mapper 访问数据。
 */
package com.crown.expense.service.document.impl;



import java.util.stream.Collectors;
import com.crown.expense.common.Java8Compat;
import com.crown.expense.dao.document.DocumentMapper;
import com.crown.expense.common.ApiException;
import com.crown.expense.common.EngineeringSpecialties;
import com.crown.expense.common.Jsons;
import com.crown.expense.common.PageResult;
import com.crown.expense.pojo.resource.Department;
import com.crown.expense.service.approval.ApprovalRoleResolver;
import com.crown.expense.service.approval.ApprovalRoleResolver.ScopeContext;
import com.crown.expense.service.approval.ApprovalService;
import com.crown.expense.service.config.ConfigService;
import com.crown.expense.security.Actor;
import com.crown.expense.service.document.DocumentQuery;
import com.crown.expense.service.document.DocumentService;
import com.crown.expense.service.document.typed.DocumentTypedStore;
import com.crown.expense.service.invoice.InvoiceDetailService;
import com.crown.expense.service.resource.AccountSetService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class DocumentServiceImpl implements DocumentService {
    private static final Logger log = LoggerFactory.getLogger(DocumentServiceImpl.class);
    /** 四类单据共用一张主表，通过 document_type 区分。 */
    private static final String DOCUMENT_TABLE = "feikong_document";
    private static final Set<String> DOCUMENT_TYPES = Java8Compat.setOf("REIMBURSEMENT", "PREAPPROVAL", "ADVANCE", "LOAN");
    private static final Map<String, String> PREFIXES = Java8Compat.mapOf("REIMBURSEMENT", "BX", "PREAPPROVAL", "SQP", "ADVANCE", "YF", "LOAN", "JZ");
    private static final Map<String, String> TYPE_NAMES = Java8Compat.mapOf("REIMBURSEMENT", "报销单", "PREAPPROVAL", "事前审批单", "ADVANCE", "预付款单", "LOAN", "借支单");
    /** 与 total_amount decimal(18,2) 保持一致的最大金额。 */
    private static final BigDecimal AMOUNT_LIMIT = new BigDecimal("9999999999999999.99");
    private static final int SUMMARY_MAX_LENGTH = 500;
    private static final int DOCUMENT_TYPE_NAME_MAX_LENGTH = 160;
    private static final int TEXT_MAX_LENGTH = 500;
    private static final int TEXTAREA_MAX_LENGTH = 1000;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE.withResolverStyle(ResolverStyle.STRICT);

    private final DocumentMapper mapper;
    private final Jsons jsons;
    private final ConfigService configs;
    private final AccountSetService accountSetService;
    private final InvoiceDetailService invoiceDetails;
    private final DocumentTypedStore typedStore;
    private final ApprovalService approvals;
    private final ApprovalRoleResolver roleResolver;

    public DocumentServiceImpl(DocumentMapper mapper, Jsons jsons, ConfigService configs, AccountSetService accountSetService,
                               InvoiceDetailService invoiceDetails, DocumentTypedStore typedStore, ApprovalService approvals,
                               ApprovalRoleResolver roleResolver) {
        this.mapper = mapper;
        this.jsons = jsons;
        this.configs = configs;
        this.accountSetService = accountSetService;
        this.invoiceDetails = invoiceDetails;
        this.typedStore = typedStore;
        this.approvals = approvals;
        this.roleResolver = roleResolver;
    }

    /** 执行业务处理；关键参数：type。 */
    @Override
    public String table(String type) {
        String normalized = type == null ? "" : type.toUpperCase();
        if (!DOCUMENT_TYPES.contains(normalized)) throw ApiException.badRequest("不支持的单据类型");
        return DOCUMENT_TABLE;
    }

    /** 查询数据；关键参数：query、actor。 */
    @Override
    public List<JsonNode> list(DocumentQuery query, Actor actor) {
        DocumentQuery normalized = query == null ? DocumentQuery.of(null) : query.normalizedType();
        if (normalized.type() != null) table(normalized.type());
        return rows(mapper.listDocuments(actor.organizationId(), actorIds(actor), normalized.type(),
                normalized.documentNo(), normalized.businessType(), normalized.summary(), normalized.status(),
                canReadOrganizationPreapprovals(normalized.type(), actor)),
                null, false);
    }

    /** 按页查询当前用户的单据；页码从 1 开始，每页最多 100 条。 */
    @Override
    public PageResult<JsonNode> page(int pageNum, int pageSize, DocumentQuery query, Actor actor) {
        int safePageNum = Math.max(1, pageNum);
        int safePageSize = Math.min(100, Math.max(1, pageSize));
        DocumentQuery normalized = query == null ? DocumentQuery.of(null) : query.normalizedType();
        if (normalized.type() != null) table(normalized.type());
        long offset = (long) (safePageNum - 1) * safePageSize;
        List<Map<String, Object>> records = mapper.pageDocuments(actor.organizationId(), actorIds(actor), normalized.type(),
                        normalized.documentNo(), normalized.businessType(), normalized.summary(), normalized.status(),
                        canReadOrganizationPreapprovals(normalized.type(), actor), safePageSize, offset);
        long total = records.isEmpty() ? 0 : decimalValue(value(records.get(0), "totalCount", "total_count")).longValue();
        for (Map<String, Object> record : records) {
            record.remove("totalCount");
            record.remove("total_count");
        }
        List<JsonNode> rows = rows(records, null, false);
        return new PageResult<>(safePageNum, safePageSize, total, rows);
    }

    @Override
    public List<String> distinctBusinessTypes(DocumentQuery query, Actor actor) {
        DocumentQuery normalized = query == null ? DocumentQuery.of(null) : query.normalizedType();
        if (normalized.type() != null) table(normalized.type());
        return mapper.distinctBusinessTypes(actor.organizationId(), actorIds(actor), normalized.type(),
                canReadOrganizationPreapprovals(normalized.type(), actor));
    }

    /** 执行业务处理；关键参数：type、actor。 */
    @Override
    public List<JsonNode> allByType(String type, Actor actor) {
        table(type);
        return rows(mapper.allByType(type, actor.organizationId()), type, true);
    }

    /** 查询数据；关键参数：type、id、actor。 */
    @Override
    public JsonNode get(String type, String id, Actor actor) {
        table(type);
        Map<String, Object> record = mapper.findById(type, id);
        requireDocumentReadAccess(type, id, record, actor);
        JsonNode doc = row(record, type);
        List<JsonNode> logs = mapper.approvalHistory(actor.organizationId(), type, id).stream().map(this::historyRow).collect(Collectors.toList());
        ObjectNode detail = jsons.mapper().createObjectNode(); detail.set("document", doc); detail.set("formData", doc.path("formData")); detail.set("history", jsons.mapper().valueToTree(logs));
        detail.set("invoiceDetails", jsons.mapper().valueToTree(
                invoiceDetails.detailsJson(actor.organizationId(), type, id)));
        String linkedPreapprovalNo = doc.path("formData").path("sourcePreapprovalId").asText("").trim();
        if (!"PREAPPROVAL".equals(type) && !Java8Compat.isBlank(linkedPreapprovalNo)) {
            Map<String, Object> linkedRecord = mapper.findByDocumentNo("PREAPPROVAL", linkedPreapprovalNo, actor.organizationId());
            if (linkedRecord != null) {
                JsonNode linkedDocument = row(linkedRecord, "PREAPPROVAL");
                ObjectNode linked = jsons.mapper().createObjectNode();
                linked.set("document", linkedDocument);
                linked.set("formData", linkedDocument.path("formData"));
                String linkedFormId = linkedDocument.path("formId").asText("");
                if (Java8Compat.isBlank(linkedFormId)) linkedFormId = linkedDocument.path("businessTypeId").asText("PREAPPROVAL");
                long linkedVersionId = linkedDocument.path("formVersionId").asLong(0L);
                try {
                    linked.set("formConfig", configs.form(linkedFormId, linkedVersionId > 0 ? linkedVersionId : null));
                } catch (RuntimeException ignored) {
                    // Preserve the saved group snapshots when a historical form definition is unavailable.
                }
                if ("ADVANCE".equals(type)) {
                    linked.set("paymentProgress", linkedPrepaymentProgress(linkedDocument, actor.organizationId()));
                }
                detail.set("linkedPreapproval", linked);
            }
        }
        if ("PREAPPROVAL".equals(type)) {
            // 事前审批单详情附带已占用额度（待审批 + 已审批完成的关联报销单），供申请单预算校验与页面展示。
            List<Map<String, Object>> committed = committedBudgetDocuments(actor.organizationId(), doc.path("documentNo").asText());
            detail.put("budgetCommittedAmount", sumAmounts(committed));
            detail.set("budgetCommittedDocuments", jsons.mapper().valueToTree(committed.stream().map(this::committedBudgetSummary).collect(Collectors.toList())));
            ObjectNode pendingSupplement = pendingBudgetSupplement(doc, type, id);
            if (pendingSupplement != null) detail.set("pendingBudgetSupplement", pendingSupplement);
        }
        Map<String, Object> nextStep = mapper.nextPendingApprovalStep(actor.organizationId(), type, id);
        if (nextStep != null) {
            ObjectNode pending = jsons.mapper().createObjectNode();
            put(pending, "stepIndex", value(nextStep, "stepIndex", "step_index"));
            put(pending, "nodeId", value(nextStep, "nodeId", "node_id"));
            put(pending, "nodeName", value(nextStep, "nodeName", "node_name"));
            put(pending, "handler", value(nextStep, "handler", "handler"));
            Object arrivedAt = value(nextStep, "arrivedAt", "arrived_at");
            if (arrivedAt != null) pending.put("arrivedAt", formatTimestamp(arrivedAt));
            detail.set("nextPendingStep", pending);
        }
        return detail;
    }

    /** 查询单据审批流程跟踪：当前审批实例步骤、待审批任务（含具体审批人）及历史记录。 */
    private ObjectNode linkedPrepaymentProgress(JsonNode preapproval, String organizationId) {
        String preapprovalNo = preapproval.path("documentNo").asText("");
        BigDecimal limit = prepaymentLimit(preapproval);
        boolean engineering = "engineering-preapproval".equals(preapproval.path("formId").asText())
                || "engineering-preapproval".equals(preapproval.path("businessTypeId").asText());
        BigDecimal advanceCommitted = sumAmounts(mapper.projectAdvances(organizationId, preapprovalNo, null));
        BigDecimal advancePaid = BigDecimal.ZERO;
        BigDecimal reimbursementPaid = BigDecimal.ZERO;
        BigDecimal reimbursementCommitted = BigDecimal.ZERO;
        if (!Java8Compat.isBlank(preapprovalNo)) {
            for (Map<String, Object> row : mapper.projectPaymentAmounts(organizationId, Java8Compat.listOf(preapprovalNo))) {
                String documentType = stringValue(value(row, "documentType", "document_type"));
                if ("ADVANCE".equals(documentType)) {
                    advancePaid = advancePaid.add(decimalValue(value(row, "paidAmount", "paid_amount")));
                } else if ("REIMBURSEMENT".equals(documentType)) {
                    reimbursementPaid = reimbursementPaid.add(decimalValue(value(row, "paidAmount", "paid_amount")));
                    reimbursementCommitted = reimbursementCommitted.add(decimalValue(value(row, "committedAmount", "committed_amount")));
                }
            }
        }
        BigDecimal paid = engineering ? advancePaid : advancePaid.add(reimbursementPaid);
        BigDecimal occupied = engineering ? advanceCommitted : advanceCommitted.add(reimbursementCommitted);
        ObjectNode progress = jsons.mapper().createObjectNode();
        progress.put("limitAmount", limit);
        progress.put("paidAmount", paid);
        progress.put("occupiedAmount", occupied);
        progress.put("remainingAmount", limit.subtract(occupied));
        return progress;
    }

    @Override
    public JsonNode flowTracking(String type, String id, Actor actor) {
        table(type);
        Map<String, Object> record = mapper.findById(type, id);
        requireDocumentReadAccess(type, id, record, actor);
        // 流程跟踪弹窗只用头信息、历史记录和审批步骤，不再组装 typed formData 和发票明细。
        List<JsonNode> logs = mapper.approvalHistory(actor.organizationId(), type, id).stream().map(this::historyRow).collect(Collectors.toList());
        Map<String, Object> tracking = approvals.tracking(actor.organizationId(), type, id, actor);
        ObjectNode result = jsons.mapper().createObjectNode();
        result.set("document", documentHeader(record, type));
        result.set("history", jsons.mapper().valueToTree(logs));
        result.set("flow", jsons.mapper().valueToTree(tracking.get("flow")));
        result.set("pendingTasks", jsons.mapper().valueToTree(tracking.get("pendingTasks")));
        put(result, "currentNode", tracking.get("currentNode"));
        put(result, "instanceStatus", tracking.get("instanceStatus"));
        return result;
    }

    @Transactional
    /** 创建或保存数据；关键参数：type、payload、actor。 */
    @Override
    public JsonNode create(String type, JsonNode payload, Actor actor) {
        table(type);
        JsonNode formData = payload.path("formData");
        validateFormDataShape(formData);
        String id = UUID.randomUUID().toString();
        String formId = jsons.text(payload, "formId", type);
        String businessTypeId = jsons.text(payload, "businessTypeId", formId);
        JsonNode options = requireDocumentOptions(formId);
        validateRequiredPreapprovalSelection(type, options, formData);
        boolean checkInvoice = options.path("needInvoice").asBoolean();
        boolean paymentDetailsEnabled = options.path("needDetail").asBoolean(false);
        JsonNode validationForm = resolveDraftForm(formId, payload);
        long formVersion = payload.path("formVersionId").asLong(jsons.number(validationForm, "formVersionId", 1));
        String documentNo = nextDocumentNo(type);
        String summary = jsons.text(payload, "summary", jsons.text(formData, "summary", TYPE_NAMES.get(type)));
        String documentTypeName = jsons.text(formData, "businessTypeName", TYPE_NAMES.get(type));
        String accountSet = jsons.text(payload, "accountSetCode", "");
        validateDraft(id, formId, validationForm, formData, summary, documentTypeName, accountSet, checkInvoice, actor);
        BigDecimal amount = amountFor(checkInvoice, formData);
        mapper.insertDocument(type, id, actor.organizationId(), documentNo, formId, businessTypeId, formVersion,
                documentTypeName, summary, accountSet, actor.id(), actor.name(), jsons.text(formData, "department", null), amount);
        return saveDraftDetails(type, id, formId, formVersion, formData, paymentDetailsEnabled, checkInvoice, actor);
    }

    @Transactional
    /** 更新数据；关键参数：type、id、payload、actor。 */
    @Override
    public JsonNode update(String type, String id, JsonNode payload, Actor actor) {
        table(type);
        JsonNode existing = lockDocument(type, id, actor);
        assertOwner(existing, actor);
        String status = existing.path("status").asText();
        if (!Java8Compat.listOf("DRAFT", "RETURNED").contains(status)) throw ApiException.conflict("当前状态不允许编辑");
        JsonNode formData = payload.path("formData");
        validateFormDataShape(formData);
        String formId = jsons.text(payload, "formId", existing.path("formId").asText());
        JsonNode options = requireDocumentOptions(formId);
        validateRequiredPreapprovalSelection(type, options, formData);
        boolean checkInvoice = options.path("needInvoice").asBoolean();
        boolean paymentDetailsEnabled = options.path("needDetail").asBoolean(false);
        JsonNode validationForm = resolveDraftForm(formId, payload);
        long formVersion = payload.path("formVersionId").asLong(jsons.number(validationForm, "formVersionId", 1));
        String summary = jsons.text(payload, "summary", jsons.text(formData, "summary", existing.path("summary").asText()));
        String documentTypeName = jsons.text(formData, "businessTypeName", existing.path("documentTypeName").asText(TYPE_NAMES.get(type)));
        String accountSet = jsons.text(payload, "accountSetCode", existing.path("accountSetCode").asText());
        validateDraft(id, formId, validationForm, formData, summary, documentTypeName, accountSet, checkInvoice, actor);
        mapper.updateDocument(formId, jsons.text(payload, "businessTypeId", formId), formVersion,
                documentTypeName, summary, accountSet, jsons.text(formData, "department", null),
                amountFor(checkInvoice, formData), id);
        return saveDraftDetails(type, id, formId, formVersion, formData, paymentDetailsEnabled, checkInvoice, actor);
    }

    private void validateDraft(String id, String formId, JsonNode validationForm, JsonNode formData,
                               String summary, String documentTypeName, String accountSet, boolean checkInvoice, Actor actor) {
        validateSummary(summary);
        validateDocumentTypeName(documentTypeName);
        validateAccountSet(accountSet, actor);
        validateFormValues(formId, validationForm, formData, false);
        validateInvoiceRows(checkInvoice, formData);
        if (checkInvoice) invoiceDetails.assertInvoiceNumbersAvailable(actor.organizationId(), id, invoiceRows(formData));
    }

    private JsonNode saveDraftDetails(String type, String id, String formId, long formVersion, JsonNode formData,
                                      boolean paymentDetailsEnabled, boolean checkInvoice, Actor actor) {
        typedStore.save(type, id, actor.organizationId(), formId, formVersion, formData, paymentDetailsEnabled);
        if (checkInvoice) {
            // 同步发票关联，新增发票待查验，已变更或删除的发票清理原查验结果。
            invoiceDetails.syncAfterSave(actor.organizationId(), type, id, invoiceRows(formData));
        }
        return findRaw(type, id);
    }

    @Transactional
    /** 删除数据；关键参数：type、id、actor。 */
    @Override
    public void delete(String type, String id, Actor actor) {
        table(type); JsonNode existing = findRaw(type, id); assertOwner(existing, actor);
        if (!Java8Compat.listOf("DRAFT", "RETURNED").contains(existing.path("status").asText()))
            throw ApiException.conflict("只有草稿或已退回的申请单可以删除");
        mapper.softDelete(id);
        mapper.deleteInvoiceClaims(actor.organizationId(), type, id);
        invoiceDetails.deleteByDocument(actor.organizationId(), type, id);
        typedStore.delete(type, id);
        approvals.deleteByDocument(actor.organizationId(), type, id);
    }

    @Transactional
    /** 提交业务数据；关键参数：type、id、actor。 */
    @Override
    public JsonNode submit(String type, String id, Actor actor) {
        return submitSaved(type, lockDocument(type, id, actor), actor);
    }

    @Override
    @Transactional
    public JsonNode submitSaved(String type, JsonNode existing, Actor actor) {
        assertOwner(existing, actor);
        String id = existing.path("documentId").asText();
        String status = existing.path("status").asText();
        if (!Java8Compat.listOf("DRAFT", "RETURNED").contains(status)) throw ApiException.conflict("当前状态不能提交");
        String formId = existing.path("formId").asText();
        JsonNode form = configs.form(formId, existing.path("formVersionId").asLong(1));
        validateFormValues(formId, form, existing.path("formData"), true);
        JsonNode options = configs.documentOptions(formId, true);
        if (options == null) options = jsons.mapper().createObjectNode();
        boolean checkInvoice = options.path("needInvoice").asBoolean();
        if (!options.path("needDetail").asBoolean(false)) {
            typedStore.clearPaymentDetails(type, id);
        }
        validateInvoiceRows(checkInvoice, existing.path("formData"));
        validatePreapprovalAndBudget(existing, options, checkInvoice, actor);
        if (checkInvoice) {
            // 未查验通过、查验结果与当前发票不一致或已被其他单据使用的，禁止提交审核。
            invoiceDetails.assertVerified(actor.organizationId(), type, id, invoiceRows(existing.path("formData")));
        }
        if (mapper.markSubmitted(type, id, actor.organizationId(), status) != 1) {
            throw ApiException.conflict("单据状态已变化，请刷新后重试");
        }
        log.info("单据提交 type={} documentNo={} id={} actor={}", type, existing.path("documentNo").asText(), id, actor.id());
        Map<String, Object> header = mapper.findById(type, id);
        ObjectNode submitted = existing.deepCopy();
        submitted.put("status", "PENDING_APPROVAL");
        if (!options.path("needDetail").asBoolean(false) && submitted.path("formData") instanceof ObjectNode) {
            removePaymentDetails((ObjectNode) submitted.path("formData"));
        }
        submitted.put("updatedAt", formatTimestamp(value(header, "updatedAt", "updated_at")));
        submitted.put("submittedAt", formatTimestamp(value(header, "submittedAt", "submitted_at")));
        return submitted;
    }

    @Transactional
    /** 执行业务处理；关键参数：type、id、payload、actor。 */
    @Override
    public JsonNode requestChange(String type, String id, JsonNode payload, Actor actor) {
        if (!"PREAPPROVAL".equals(type)) throw ApiException.badRequest("当前仅支持事前审批单变更");
        JsonNode existing = findRaw(type, id); assertOwner(existing, actor);
        if (!Java8Compat.listOf("APPROVED", "EFFECTIVE", "CHANGED").contains(existing.path("status").asText())) throw ApiException.conflict("只有已生效的事前审批单可以发起变更");
        String reason = jsons.text(payload, "changeReason", "").trim();
        if (Java8Compat.isBlank(reason)) throw ApiException.badRequest("变更说明不能为空");
        JsonNode formData = payload.path("formData");
        validateFormDataShape(formData);
        String formId = jsons.text(payload, "formId", existing.path("formId").asText());
        JsonNode form = requireForm(formId);
        if (payload.hasNonNull("formVersionId")) {
            form = configs.form(formId, payload.path("formVersionId").asLong(form.path("formVersionId").asLong(1)));
        }
        String summary = jsons.text(payload, "summary", jsons.text(formData, "summary", existing.path("summary").asText()));
        validateSummary(summary);
        validateFormValues(formId, form, formData, true);
        validateInvoiceRows(formId, formData);
        String accountSet = jsons.text(payload, "accountSetCode", existing.path("accountSetCode").asText());
        validateAccountSet(accountSet, actor);
        String changeType = jsons.text(payload, "changeType", "CHANGE").trim().toUpperCase();
        if (!Java8Compat.listOf("CHANGE", "BUDGET_SUPPLEMENT").contains(changeType)) throw ApiException.badRequest("不支持的变更类型");
        BigDecimal newAmount = amountFor(formId, formData);
        if ("BUDGET_SUPPLEMENT".equals(changeType) && newAmount.compareTo(documentAmount(existing)) <= 0)
            throw ApiException.badRequest("立项补充申请金额必须大于原立项金额");

        String changeId = UUID.randomUUID().toString();
        Map<String, Object> change = new java.util.LinkedHashMap<>();
        change.put("changeId", changeId);
        change.put("type", type);
        change.put("id", id);
        change.put("formId", formId);
        change.put("businessTypeId", jsons.text(payload, "businessTypeId", formId));
        change.put("formVersion", jsons.number(payload, "formVersionId", 1));
        change.put("changeType", changeType);
        change.put("summary", summary);
        change.put("accountSet", accountSet);
        change.put("documentTypeName", jsons.text(formData, "businessTypeName", TYPE_NAMES.get(type)));
        change.put("department", jsons.text(formData, "department", null));
        change.put("amount", newAmount);
        change.put("reason", reason);
        String supplementReason = jsons.text(payload, "supplementReason", "").trim();
        change.put("supplementReason", Java8Compat.isBlank(supplementReason) ? null : supplementReason);
        change.put("actorId", actor.id());
        change.put("actorName", actor.name());
        mapper.markChangePending(reason, id);
        mapper.insertChange(change);
        JsonNode options = requireDocumentOptions(formId);
        ObjectNode changeFormData = formData.deepCopy();
        if (!options.path("needDetail").asBoolean(false)) removePaymentDetails(changeFormData);
        insertChangeFields(changeId, changeFormData);
        mapper.updateSubmittedAt(id);
        return findRaw(type, id);
    }

    /** 把变更后的 formData 拆成字段级明细。 */
    private void insertChangeFields(String changeId, JsonNode formData) {
        int order = 0;
        Iterator<Map.Entry<String, JsonNode>> fields = formData.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            JsonNode value = entry.getValue();
            if (value == null || value.isNull() || value.isMissingNode()) continue;
            String valueType;
            String valueText;
            if (value.isNumber()) {
                valueType = "NUMBER";
                valueText = value.asText();
            } else if (value.isBoolean()) {
                valueType = "BOOLEAN";
                valueText = value.asText();
            } else if (value.isObject() || value.isArray()) {
                valueType = "JSON";
                valueText = jsons.write(value);
                if (valueText.length() > 60000) {
                    throw ApiException.badRequest("变更字段[" + entry.getKey() + "]内容过大，无法保存");
                }
            } else {
                valueType = "TEXT";
                valueText = truncate(value.asText(""), 60000);
            }
            Map<String, Object> field = new java.util.LinkedHashMap<>();
            field.put("changeId", changeId);
            field.put("fieldKey", entry.getKey());
            field.put("valueType", valueType);
            field.put("valueText", valueText);
            field.put("sortOrder", order++);
            mapper.insertChangeField(field);
        }
    }

    /** 执行业务处理；关键参数：type、id。 */
    @Override
    public JsonNode latestPendingChange(String type, String id) {
        Map<String, Object> change = mapper.latestPendingChange(type, id);
        return change == null ? null : pendingChange(change);
    }

    /** 把变更头 + 字段明细还原成前端原有变更 JSON。 */
    private JsonNode pendingChange(Map<String, Object> change) {
        ObjectNode result = jsons.mapper().createObjectNode();
        String changeId = stringValue(value(change, "changeId", "change_id"));
        result.put("changeId", changeId);
        put(result, "formId", value(change, "formId", "form_id"));
        put(result, "businessTypeId", value(change, "businessTypeId", "business_type_id"));
        Object formVersion = value(change, "formVersionId", "form_version_id");
        result.put("formVersionId", formVersion instanceof Number ? ((Number) formVersion).longValue() : 1L);
        put(result, "summary", value(change, "summary", "summary"));
        put(result, "accountSetCode", value(change, "accountSetCode", "account_set_code"));
        put(result, "changeReason", value(change, "changeReason", "change_reason"));
        ObjectNode formData = result.putObject("formData");
        for (Map<String, Object> field : mapper.pendingChangeFields(changeId)) {
            String key = stringValue(value(field, "fieldKey", "field_key"));
            if (Java8Compat.isBlank(key)) continue;
            formData.set(key, changeFieldValue(
                    stringValue(value(field, "valueType", "value_type")),
                    stringValue(value(field, "valueText", "value_text"))));
        }
        return result;
    }

    private JsonNode changeFieldValue(String type, String text) {
        if (text == null) return jsons.mapper().getNodeFactory().nullNode();
        String valueType = type == null ? "TEXT" : type;
        switch (valueType) {
            case "NUMBER":
                try { return jsons.mapper().getNodeFactory().numberNode(new BigDecimal(text)); }
                catch (NumberFormatException ignored) { return jsons.mapper().getNodeFactory().textNode(text); }
            case "BOOLEAN":
                return jsons.mapper().getNodeFactory().booleanNode(Boolean.parseBoolean(text));
            case "JSON":
                return jsons.parse(text);
            default:
                return jsons.mapper().getNodeFactory().textNode(text);
        }
    }

    @Transactional
    /** 执行业务处理；关键参数：type、id、approved。 */
    @Override
    public void resolvePendingChange(String type, String id, boolean approved) {
        Map<String, Object> pendingChange = mapper.latestPendingChange(type, id);
        if (pendingChange == null) return;
        JsonNode change = pendingChange(pendingChange);
        String changeId = stringValue(value(pendingChange, "changeId", "change_id"));
        if (approved) {
            JsonNode changeData = change.path("formData");
            ObjectNode formData = changeData.isObject()
                    ? ((ObjectNode) changeData).deepCopy() : jsons.mapper().createObjectNode();
            String formId = jsons.text(change, "formId", type);
            long formVersion = change.path("formVersionId").asLong(1);
            JsonNode existing = findRaw(type, id);
            String organizationId = existing.path("organizationId").asText("1");
            Object headerAmount = value(pendingChange, "totalAmount", "total_amount");
            BigDecimal amount;
            if (headerAmount instanceof Number) amount = new BigDecimal(headerAmount.toString());
            else if (headerAmount instanceof BigDecimal) amount = (BigDecimal) headerAmount;
            else amount = amountFor(formId, changeData);
            String changeType = stringValue(value(pendingChange, "changeType", "change_type"));
            if ("BUDGET_SUPPLEMENT".equalsIgnoreCase(changeType)) {
                // 预算补充审批通过：金额更新为补充后金额，并把本次补充申请表单信息依次追加到原事前审批单。
                formData.put("amount", amount);
                if (formData.has("totalAmount")) formData.put("totalAmount", amount);
                appendBudgetSupplement(formData, pendingChange, change, existing, amount);
            } else if (!formData.has("budgetSupplements") && existing.path("formData").path("budgetSupplements").isArray()) {
                // 普通变更未携带补充申请记录时保留原事前审批单已有的补充记录。
                formData.set("budgetSupplements", existing.path("formData").path("budgetSupplements").deepCopy());
            }
            mapper.updateChangeApproved(formId, jsons.text(change, "businessTypeId", formId), formVersion,
                    jsons.text(change, "documentTypeName", TYPE_NAMES.get(type)),
                    jsons.text(change, "summary", existing.path("summary").asText()),
                    jsons.text(change, "accountSetCode", existing.path("accountSetCode").asText()),
                    jsons.text(change, "department", null), amount, id);
            // 单据主表更新后必须同步 typed 侧表，运行期读取不再回退 JSON。
            boolean paymentDetailsEnabled = requireDocumentOptions(formId).path("needDetail").asBoolean(false);
            typedStore.save(type, id, organizationId, formId, formVersion, formData, paymentDetailsEnabled);
        } else {
            mapper.updateChangeReturned(id);
        }
        mapper.resolveChange(approved ? "APPROVED" : "RETURNED", changeId);
    }

    /** 把本次预算补充申请（追加金额、补充前后额度、事由、申请人、时间）追加到原事前审批单的补充记录列表末尾。 */
    private void appendBudgetSupplement(ObjectNode formData, Map<String, Object> pendingChange, JsonNode change,
                                        JsonNode existing, BigDecimal amount) {
        ArrayNode supplements = jsons.mapper().createArrayNode();
        JsonNode previous = formData.path("budgetSupplements");
        if (!previous.isArray()) previous = existing.path("formData").path("budgetSupplements");
        if (previous.isArray()) for (JsonNode item : previous) supplements.add(item.deepCopy());
        BigDecimal previousAmount = documentAmount(existing);
        ObjectNode record = supplements.addObject();
        record.put("sequence", supplements.size());
        record.put("changeId", stringValue(value(pendingChange, "changeId", "change_id")));
        record.put("additionalAmount", amount.subtract(previousAmount));
        record.put("previousAmount", previousAmount);
        record.put("amountAfter", amount);
        record.put("reason", budgetSupplementReason(pendingChange, change));
        String requestedBy = stringValue(value(pendingChange, "requestedBy", "requested_by"));
        String requestedByName = stringValue(value(pendingChange, "requestedByName", "requested_by_name"));
        record.put("applicantId", requestedBy);
        record.put("applicantName", requestedByName == null || Java8Compat.isBlank(requestedByName) ? requestedBy : requestedByName);
        record.put("appliedAt", formatTimestamp(value(pendingChange, "requestedAt", "requested_at")));
        record.put("approvedAt", formatTimestamp(LocalDateTime.now()));
        record.put("status", "APPROVED");
        formData.set("budgetSupplements", supplements);
    }

    /** 立项预算补充申请原因：优先取独立保存的补充事由，兼容旧记录从变更说明中提取。 */
    private String budgetSupplementReason(Map<String, Object> pendingChange, JsonNode change) {
        String stored = stringValue(value(pendingChange, "supplementReason", "supplement_reason"));
        if (stored != null && !Java8Compat.isBlank(stored)) return stored.trim();
        String reason = jsons.text(change, "changeReason", "").trim();
        String prefix = "立项预算补充申请：";
        if (reason.startsWith(prefix)) {
            String body = reason.substring(prefix.length());
            int marker = body.indexOf("；申请追加");
            if (marker >= 0) body = body.substring(0, marker);
            if (!Java8Compat.isBlank(body)) return body.trim();
        }
        return reason;
    }

    /** 事前审批单当前待审批的预算补充申请（补充审批中查看时展示补充后金额与申请原因）；没有则返回 null。 */
    private ObjectNode pendingBudgetSupplement(JsonNode document, String type, String id) {
        if (!"PREAPPROVAL".equalsIgnoreCase(type)) return null;
        Map<String, Object> pendingChange = mapper.latestPendingChange(type, id);
        if (pendingChange == null) return null;
        String changeType = stringValue(value(pendingChange, "changeType", "change_type"));
        if (!"BUDGET_SUPPLEMENT".equalsIgnoreCase(changeType)) return null;
        JsonNode change = pendingChange(pendingChange);
        Object headerAmount = value(pendingChange, "totalAmount", "total_amount");
        BigDecimal amountAfter;
        if (headerAmount instanceof Number) amountAfter = new BigDecimal(headerAmount.toString());
        else if (headerAmount instanceof BigDecimal) amountAfter = (BigDecimal) headerAmount;
        else amountAfter = BigDecimal.ZERO;
        if (amountAfter.signum() <= 0) amountAfter = amountFor(jsons.text(change, "formId", type), change.path("formData"));
        JsonNode existingSupplements = document.path("formData").path("budgetSupplements");
        int sequence = existingSupplements.isArray() ? existingSupplements.size() + 1 : 1;
        String requestedBy = stringValue(value(pendingChange, "requestedBy", "requested_by"));
        String requestedByName = stringValue(value(pendingChange, "requestedByName", "requested_by_name"));
        BigDecimal previousAmount = documentAmount(document);
        ObjectNode record = jsons.mapper().createObjectNode();
        record.put("sequence", sequence);
        record.put("changeId", stringValue(value(pendingChange, "changeId", "change_id")));
        record.put("additionalAmount", amountAfter.subtract(previousAmount));
        record.put("previousAmount", previousAmount);
        record.put("amountAfter", amountAfter);
        record.put("reason", budgetSupplementReason(pendingChange, change));
        record.put("applicantId", requestedBy);
        record.put("applicantName", requestedByName == null || Java8Compat.isBlank(requestedByName) ? requestedBy : requestedByName);
        record.put("appliedAt", formatTimestamp(value(pendingChange, "requestedAt", "requested_at")));
        record.put("status", "PENDING");
        return record;
    }

    /** 关联付款关闭时剔除所有新旧付款字段，避免隐藏字段继续写入或随单提交。 */
    private void removePaymentDetails(ObjectNode formData) {
        for (String key : Java8Compat.listOf("paymentDetails", "paymentRows", "paymentAmount", "payeeName", "payeeUnit", "bankName", "bankAccount")) {
            formData.remove(key);
        }
    }

    private String truncate(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }

    /** 可供当前人员关联的生效事前审批单：仅返回所属部门/门店落在当前人员角色管理范围内的单据。 */
    @Override
    public List<JsonNode> preapprovalOptions(Actor actor, List<String> formIds) {
        ScopeContext scopeContext = roleResolver.context(actor);
        boolean[] all = new boolean[]{false};
        Set<String> managedOrgIds = new HashSet<>(roleResolver.manageableOrgIds(scopeContext, actor, all));
        List<String> allowedFormIds = formIds == null ? Java8Compat.listOf() : formIds.stream()
                .filter(id -> id != null && !Java8Compat.isBlank(id)).distinct().limit(100).collect(Collectors.toList());
        List<JsonNode> documents = rows(mapper.preapprovalOptions(actor.organizationId(), allowedFormIds), "PREAPPROVAL", false).stream()
                .filter(document -> inManagementScope(document, scopeContext, managedOrgIds, all[0]))
                .collect(Collectors.toList());
        if (documents.isEmpty()) return documents;
        List<String> sourceNos = documents.stream().map(document -> document.path("documentNo").asText())
                .filter(no -> !Java8Compat.isBlank(no)).distinct().collect(Collectors.toList());
        if (sourceNos.isEmpty()) return documents;
        Map<String, List<Map<String, Object>>> advancesBySource = new HashMap<>();
        mapper.projectAdvances(actor.organizationId(), null, sourceNos).forEach(advance ->
                advancesBySource.computeIfAbsent(stringValue(value(advance, "sourcePreapprovalNo", "source_preapproval_no")), ignored -> new ArrayList<>()).add(advance));
        Map<String, List<Map<String, Object>>> committedBySource = new HashMap<>();
        mapper.budgetCommittedReimbursements(actor.organizationId(), sourceNos).forEach(committed ->
                committedBySource.computeIfAbsent(stringValue(value(committed, "sourcePreapprovalNo", "source_preapproval_no")), ignored -> new ArrayList<>()).add(committed));
        Map<String, BigDecimal> paidAdvancesBySource = new HashMap<>();
        Map<String, Map<String, BigDecimal>> paidReimbursementsBySource = new HashMap<>();
        Map<String, Map<String, BigDecimal>> committedReimbursementsBySource = new HashMap<>();
        for (Map<String, Object> row : mapper.projectPaymentAmounts(actor.organizationId(), sourceNos)) {
            String sourceNo = stringValue(value(row, "sourcePreapprovalNo", "source_preapproval_no"));
            BigDecimal paid = decimalValue(value(row, "paidAmount", "paid_amount"));
            if ("ADVANCE".equals(value(row, "documentType", "document_type"))) {
                paidAdvancesBySource.put(sourceNo, paid);
            } else {
                String name = stringValue(value(row, "specialtyName", "specialty_name"));
                paidReimbursementsBySource.computeIfAbsent(sourceNo, ignored -> new HashMap<>())
                        .put(name == null ? "" : name, paid);
                if (name != null) {
                    committedReimbursementsBySource.computeIfAbsent(sourceNo, ignored -> new HashMap<>())
                            .put(name, decimalValue(value(row, "committedAmount", "committed_amount")));
                }
            }
        }
        Map<String, JsonNode> legacyForms = new HashMap<>();
        for (JsonNode document : documents) {
            if (!(document instanceof ObjectNode)) continue;
            ObjectNode item = (ObjectNode) document;
            String documentNo = document.path("documentNo").asText();
            List<Map<String, Object>> advances = advancesBySource.getOrDefault(documentNo, Java8Compat.listOf());
            BigDecimal used = advances.stream().map(a -> decimalValue(value(a, "totalAmount", "total_amount"))).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal limit = prepaymentLimit(document);
            item.put("advanceLimitAmount", limit);
            item.put("advanceAmount", used);
            item.put("advanceRemainingAmount", limit.subtract(used).max(BigDecimal.ZERO));
            item.set("advanceDocuments", jsons.mapper().valueToTree(advances.stream().map(this::advanceSummary).collect(Collectors.toList())));
            // 立项额度占用：同一事前审批单下所有待审批或已审批完成的报销单金额合计。
            List<Map<String, Object>> committedDocuments = committedBySource.getOrDefault(documentNo, Java8Compat.listOf());
            BigDecimal committed = sumAmounts(committedDocuments);
            BigDecimal budgetLimit = documentAmount(document);
            item.put("budgetCommittedAmount", committed);
            item.put("budgetRemainingAmount", budgetLimit.subtract(committed).max(BigDecimal.ZERO));
            item.set("budgetCommittedDocuments", jsons.mapper().valueToTree(committedDocuments.stream().map(this::committedBudgetSummary).collect(Collectors.toList())));
            BigDecimal paidAdvances = paidAdvancesBySource.getOrDefault(documentNo, BigDecimal.ZERO);
            Map<String, BigDecimal> paidByName = paidReimbursementsBySource.getOrDefault(documentNo, Java8Compat.mapOf());
            BigDecimal paidTotal = paidByName.values().stream().reduce(paidAdvances, BigDecimal::add);
            item.put("paidAdvanceAmount", paidAdvances);
            item.put("projectPaidAmount", paidTotal);
            item.put("projectCommittedAmount", committed.add(used));
            Map<String, BigDecimal> committedByName = committedReimbursementsBySource.getOrDefault(documentNo, Java8Compat.mapOf());
            List<Map<String, Object>> specialtyBudgets = specialtyBudgets(document, paidByName, committedByName,
                    paidAdvances, used, legacyForms);
            item.set("specialtyBudgets", jsons.mapper().valueToTree(specialtyBudgets));
        }
        return documents;
    }

    private List<JsonNode> specialtyGroups(JsonNode document, Map<String, JsonNode> legacyForms) {
        JsonNode formData = document.path("formData");
        JsonNode snapshots = formData.path("selectedFormGroups");
        List<JsonNode> groups = new ArrayList<>();
        if (snapshots.isArray() && !snapshots.isEmpty()) {
            snapshots.forEach(groups::add);
            return groups;
        }
        String formId = document.path("formId").asText();
        JsonNode selectedIds = formData.path("selectedFormGroupIds");
        JsonNode selectedNames = formData.path("selectedFormGroupNames");
        boolean hasSelection = !selectedIds.isEmpty() || !selectedNames.isEmpty();
        if (!hasSelection && !Java8Compat.listOf("engineering-preapproval", "rent-preapproval", "travel-preapproval").contains(formId)) return groups;
        long version = document.path("formVersionId").asLong(1);
        JsonNode form = legacyForms.computeIfAbsent(formId + ":" + version, ignored -> {
            try {
                return configs.form(formId, version);
            } catch (ApiException e) {
                log.debug("无法读取历史表单专项配置 formId={}, version={}", formId, version, e);
                return jsons.mapper().missingNode();
            }
        });
        for (JsonNode group : form.path("groups")) {
            String name = group.path("name").asText();
            if (hasSelection) {
                if (containsText(selectedIds, group.path("id").asText()) || containsText(selectedNames, name)) groups.add(group);
            } else if (name.endsWith("专项")) {
                for (JsonNode field : group.path("fields")) {
                    JsonNode stored = formData.path(field.path("key").asText());
                    if (!stored.isMissingNode() && !stored.isNull() && !Java8Compat.isBlank(stored.asText(""))) {
                        groups.add(group);
                        break;
                    }
                }
            }
        }
        return groups;
    }

    private boolean containsText(JsonNode values, String sought) {
        if (Java8Compat.isBlank(sought)) return false;
        for (JsonNode value : values) if (sought.equals(value.asText())) return true;
        return false;
    }

    private List<Map<String, Object>> specialtyBudgets(JsonNode document, Map<String, BigDecimal> paidByName,
                                                       Map<String, BigDecimal> committedByName, BigDecimal paidAdvances,
                                                       BigDecimal committedAdvances, Map<String, JsonNode> legacyForms) {
        JsonNode formData = document.path("formData");
        List<JsonNode> groups = specialtyGroups(document, legacyForms);
        boolean engineering = "engineering-preapproval".equals(document.path("formId").asText());
        List<Map<String, Object>> result = new ArrayList<>();
        for (JsonNode group : groups) {
            String name = group.path("name").asText("").trim();
            if (Java8Compat.isBlank(name)) continue;
            boolean renovation = engineering && "硬装专项".equals(EngineeringSpecialties.title(group.path("id").asText(), name));
            BigDecimal budget = null;
            for (JsonNode field : group.path("fields")) {
                String key = field.path("key").asText();
                if (isApplicationAmountKey(key)) continue;
                String normalizedKey = key.toLowerCase(Locale.ROOT);
                String label = field.path("label").asText("");
                if (!(normalizedKey.contains("budget") || normalizedKey.endsWith("estimate") || label.contains("预算金额")
                        || label.contains("预计含税金额") || label.contains("预估含税金额"))) continue;
                String amount = formData.path(key).asText("").trim().replace(",", "");
                if (amount.isEmpty()) continue;
                try { budget = new BigDecimal(amount); } catch (NumberFormatException ignored) { continue; }
                break;
            }
            BigDecimal paid = groups.size() == 1
                    ? paidByName.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                    : paidByName.getOrDefault(name, BigDecimal.ZERO);
            BigDecimal committed = groups.size() == 1
                    ? committedByName.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                    : committedByName.getOrDefault(name, BigDecimal.ZERO);
            if (renovation && groups.size() > 1) {
                paid = paid.add(paidByName.getOrDefault("装修专项", BigDecimal.ZERO))
                        .add(paidByName.getOrDefault("硬装专项", BigDecimal.ZERO));
                committed = committed.add(committedByName.getOrDefault("装修专项", BigDecimal.ZERO))
                        .add(committedByName.getOrDefault("硬装专项", BigDecimal.ZERO));
            }
            if (renovation || (!engineering && groups.size() == 1)) {
                paid = paid.add(paidAdvances);
                committed = committed.add(committedAdvances);
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", name);
            row.put("renovation", renovation);
            row.put("budgetAmount", budget);
            row.put("paidAmount", paid);
            row.put("committedAmount", committed);
            row.put("remainingAmount", budget == null ? null : budget.subtract(committed));
            result.add(row);
        }
        return result;
    }

    @Override
    public PageResult<JsonNode> pageProjectLedger(int pageNum, int pageSize, String preapprovalNo, String projectName, String department,
                                                   String applicant, String status, Actor actor) {
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        long offset = (long) (safePage - 1) * safeSize;
        List<Map<String, Object>> records = mapper.pageProjectLedger(actor.organizationId(), preapprovalNo, projectName, department, applicant, status, safeSize, offset);
        long total = records.isEmpty() ? 0 : decimalValue(value(records.get(0), "totalCount", "total_count")).longValue();
        List<JsonNode> rows = records.stream().map(this::projectLedgerRow).collect(Collectors.toList());
        return new PageResult<>(safePage, safeSize, total, rows);
    }

    @Override
    public JsonNode projectLedgerDetail(String documentId, Actor actor) {
        Map<String, Object> record = mapper.projectLedgerDetail(actor.organizationId(), documentId);
        if (record == null) throw ApiException.notFound("项目台账记录不存在");
        JsonNode document = row(record, "PREAPPROVAL");
        String formId = document.path("formId").asText();
        if (Java8Compat.isBlank(formId)) formId = document.path("businessTypeId").asText("PREAPPROVAL");
        if (Java8Compat.isBlank(formId)) formId = "PREAPPROVAL";
        long storedFormVersionId = document.path("formVersionId").asLong(0L);
        Long formVersionId = storedFormVersionId > 0 ? storedFormVersionId : null;
        // Use the form definition version stored on this document, not the currently published version.
        JsonNode formConfig = configs.form(formId, formVersionId);
        ObjectNode result = jsons.mapper().createObjectNode();
        result.set("document", document);
        result.set("formData", document.path("formData"));
        result.set("formConfig", formConfig);
        List<Map<String, Object>> advances = mapper.projectAdvances(actor.organizationId(), document.path("documentNo").asText(), null);
        BigDecimal advanceAmount = advances.stream().map(a -> decimalValue(value(a, "totalAmount", "total_amount"))).reduce(BigDecimal.ZERO, BigDecimal::add);
        result.put("advanceLimitAmount", prepaymentLimit(document));
        result.put("advanceAmount", advanceAmount);
        result.set("advanceDocuments", jsons.mapper().valueToTree(advances.stream().map(this::advanceSummary).collect(Collectors.toList())));
        ObjectNode pendingSupplement = pendingBudgetSupplement(document, "PREAPPROVAL", documentId);
        if (pendingSupplement != null) result.set("pendingBudgetSupplement", pendingSupplement);
        return result;
    }

    private JsonNode projectLedgerRow(Map<String, Object> record) {
        ObjectNode item = jsons.mapper().createObjectNode();
        String id = stringValue(value(record, "documentId", "document_id"));
        String documentNo = stringValue(value(record, "documentNo", "document_no"));
        String name = stringValue(value(record, "projectName", "project_name"));
        String summary = stringValue(value(record, "summary", "summary"));
        if (name == null) name = "";
        if (summary == null) summary = "";
        BigDecimal budget = decimalValue(value(record, "totalAmount", "total_amount"));
        BigDecimal reimbursed = decimalValue(value(record, "reimbursedAmount", "reimbursed_amount"));
        BigDecimal advanceAmount = decimalValue(value(record, "advanceAmount", "advance_amount"));
        item.put("id", id); item.put("documentId", id); item.put("documentType", "PREAPPROVAL");
        item.put("documentNo", documentNo); item.put("preapprovalNo", documentNo);
        item.put("preapprovalTitle", stringValue(value(record, "documentTypeName", "document_type_name")));
        put(item, "organizationId", value(record, "organizationId", "organization_id"));
        put(item, "formId", value(record, "formId", "form_id"));
        put(item, "businessTypeId", value(record, "businessTypeId", "business_type_id"));
        put(item, "applicantId", value(record, "applicantId", "applicant_id"));
        put(item, "applicantName", value(record, "applicantName", "applicant_name"));
        put(item, "department", value(record, "department", "department"));
        put(item, "summary", summary);
        put(item, "status", value(record, "projectStatus", "project_status"));
        item.put("totalAmount", budget); item.put("formData", jsons.mapper().createObjectNode());
        item.put("advanceAmount", advanceAmount);
        Object formVersion = value(record, "formVersionId", "form_version_id");
        item.put("formVersionId", formVersion instanceof Number ? ((Number) formVersion).longValue() : 0L);
        BigDecimal remaining = budget.subtract(reimbursed).max(BigDecimal.ZERO);
        item.put("projectName", Java8Compat.isBlank(name) ? summary : name);
        item.put("projectType", stringValue(value(record, "documentTypeName", "document_type_name")));
        item.put("applicationAmount", budget); item.put("projectAmount", budget); item.put("reimbursedAmount", reimbursed);
        item.put("availableAmount", remaining);
        Object submittedAt = value(record, "submittedAt", "submitted_at");
        if (submittedAt != null) item.put("submittedAt", submittedAt.toString());
        return item;
    }

    private BigDecimal decimalValue(Object value) {
        if (value instanceof BigDecimal) return (BigDecimal) value;
        if (value instanceof Number) return new BigDecimal(value.toString());
        if (value == null) return BigDecimal.ZERO;
        try { return new BigDecimal(value.toString()); }
        catch (NumberFormatException ignored) { return BigDecimal.ZERO; }
    }

    /** 查询数据；关键参数：type、id。 */
    @Override
    public JsonNode findRaw(String type, String id) {
        table(type);
        Map<String, Object> record = mapper.findById(type, id);
        JsonNode doc = record == null ? null : row(record, type);
        if (doc == null) throw ApiException.notFound("单据不存在");
        return doc;
    }

    @Override
    public void assertCanVerifyInvoices(String type, String id, Actor actor) {
        table(type);
        Map<String, Object> record = mapper.findById(type, id);
        if (record == null) throw ApiException.notFound("单据不存在");
        if (!actor.organizationId().equals(stringValue(value(record, "organizationId", "organization_id")))
                || !isApplicant(stringValue(value(record, "applicantId", "applicant_id")), actor)) {
            throw new ApiException(org.springframework.http.HttpStatus.FORBIDDEN, "仅申请人可以查验此单据的发票");
        }
        String status = stringValue(value(record, "status", "status"));
        if (!"DRAFT".equals(status) && !"RETURNED".equals(status)) {
            throw ApiException.conflict("当前单据状态不允许查验发票");
        }
    }

    private JsonNode lockDocument(String type, String id, Actor actor) {
        table(type);
        Map<String, Object> record = mapper.lockById(type, id, actor.organizationId());
        if (record == null) throw ApiException.notFound("单据不存在");
        return row(record, type);
    }

    /** 查询数据；关键参数：type、documentNo、organizationId。 */
    @Override
    public JsonNode findByDocumentNo(String type, String documentNo, String organizationId) {
        table(type);
        Map<String, Object> record = mapper.findByDocumentNo(type, documentNo, organizationId);
        JsonNode doc = record == null ? null : row(record, type);
        if (doc == null) throw ApiException.notFound("未找到对应单据");
        return doc;
    }

    /** 更新数据；关键参数：type、id、organizationId、status。 */
    @Override
    public void updateApprovalStatus(String type, String id, String organizationId, String status) {
        table(type);
        mapper.updateApprovalStatus(type, status, organizationId, id);
    }

    /** 执行业务处理；关键参数：String、record。 */
    private JsonNode row(Map<String, Object> record) {
        return row(record, stringValue(value(record, "documentType", "document_type")));
    }

    /** 单条单据完整映射（含明细/付款/附件/扩展属性）。 */
    private JsonNode row(Map<String, Object> record, String type) {
        return rows(Java8Compat.listOf(record), type, true).get(0);
    }

    /**
     * 批量映射单据行：typed 侧表按单据类型分组后用 IN 查询一次性加载，避免逐行 N+1。
     * includeDetails=false 用于列表/选项，只加载业务字段，不组装明细、付款、附件等大字段。
     */
    private List<JsonNode> rows(List<Map<String, Object>> records, String fixedType, boolean includeDetails) {
        if (records == null || records.isEmpty()) return Java8Compat.listOf();
        Map<String, List<DocumentTypedStore.DocumentInput>> inputsByType = new LinkedHashMap<>();
        for (Map<String, Object> record : records) {
            String type = fixedType != null ? fixedType : stringValue(value(record, "documentType", "document_type"));
            String id = stringValue(value(record, "documentId", "document_id"));
            Object version = value(record, "formVersionId", "form_version_id");
            Object amount = value(record, "totalAmount", "total_amount");
            BigDecimal totalAmount = null;
            if (amount instanceof BigDecimal) totalAmount = (BigDecimal) amount;
            else if (amount instanceof Number) totalAmount = new BigDecimal(amount.toString());
            inputsByType.computeIfAbsent(type, ignored -> new ArrayList<>())
                    .add(new DocumentTypedStore.DocumentInput(id,
                            stringValue(value(record, "organizationId", "organization_id")),
                            stringValue(value(record, "formId", "form_id")),
                            version instanceof Number ? ((Number) version).longValue() : 0L,
                            stringValue(value(record, "summary", "summary")),
                            totalAmount,
                            stringValue(value(record, "department", "department")),
                            stringValue(value(record, "documentTypeName", "document_type_name"))));
        }
        Map<String, DocumentTypedStore.AssembledDocument> assembledById = new HashMap<>();
        for (Map.Entry<String, List<DocumentTypedStore.DocumentInput>> entry : inputsByType.entrySet()) {
            assembledById.putAll(typedStore.assembleBatch(entry.getKey(), entry.getValue(), includeDetails));
        }
        List<JsonNode> result = new ArrayList<>(records.size());
        for (Map<String, Object> record : records) {
            String type = fixedType != null ? fixedType : stringValue(value(record, "documentType", "document_type"));
            String id = stringValue(value(record, "documentId", "document_id"));
            result.add(row(record, type, assembledById.get(id)));
        }
        return result;
    }

    /** 单据主表字段映射（不含 typed 侧表数据）。 */
    private ObjectNode documentBase(Map<String, Object> record, String type) {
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
        BigDecimal totalAmount = null;
        if (amount instanceof BigDecimal) totalAmount = (BigDecimal) amount;
        else if (amount instanceof Number) totalAmount = new BigDecimal(amount.toString());
        if (totalAmount != null) item.put("totalAmount", totalAmount);
        else item.putNull("totalAmount");
        Object changeRequest = value(record, "changeRequest", "change_request");
        item.put("changeRequest", changeRequest != null && (Boolean.parseBoolean(changeRequest.toString()) || "1".equals(changeRequest.toString())));
        put(item, "changeReason", value(record, "changeReason", "change_reason"));
        return item;
    }

    private void appendTimestamps(ObjectNode item, Map<String, Object> record) {
        Object created = value(record, "createdAt", "created_at");
        Object updated = value(record, "updatedAt", "updated_at");
        item.put("createdAt", formatTimestamp(created)); item.put("updatedAt", formatTimestamp(updated));
        Object submitted = value(record, "submittedAt", "submitted_at");
        if (submitted != null) item.put("submittedAt", formatTimestamp(submitted));
        if (created instanceof java.util.Date) item.put("createdAtMillis", ((java.util.Date) created).getTime());
    }

    /** 单据头信息（主表字段 + 时间）；供流程跟踪等只需头信息的场景使用。 */
    private ObjectNode documentHeader(Map<String, Object> record, String type) {
        ObjectNode item = documentBase(record, type);
        appendTimestamps(item, record);
        return item;
    }

    /** 执行业务处理；关键参数：String、record、type、assembled。 */
    private JsonNode row(Map<String, Object> record, String type, DocumentTypedStore.AssembledDocument assembled) {
        ObjectNode item = documentBase(record, type);
        ObjectNode typedForm = assembled == null ? null : assembled.formData();
        if ("PREAPPROVAL".equals(type) && typedForm != null) {
            if (EngineeringSpecialties.FORM_ID.equals(item.path("formId").asText())) {
                if (typedForm.path("selectedFormGroups") instanceof ArrayNode) EngineeringSpecialties.orderGroups((ArrayNode) typedForm.path("selectedFormGroups"));
                if (typedForm.path("selectedFormGroupNames") instanceof ArrayNode) {
                    ArrayNode names = (ArrayNode) typedForm.path("selectedFormGroupNames");
                    for (int index = 0; index < names.size(); index++) {
                        String name = EngineeringSpecialties.title(null, names.get(index).asText());
                        names.set(index, jsons.mapper().getNodeFactory().textNode(name));
                    }
                }
            }
            for (JsonNode group : typedForm.path("selectedFormGroups")) {
                if (group instanceof ObjectNode) {
                    ObjectNode snapshot = (ObjectNode) group;
                    snapshot.set("fields", separateSpecialtyAmountFields(snapshot.path("id").asText(), snapshot.path("fields")));
                }
            }
        }
        item.set("formData", typedForm == null ? jsons.mapper().createObjectNode() : typedForm);
        ObjectNode business = assembled == null ? null : assembled.business();
        if (business != null && !business.isEmpty()) {
            item.set("business", business);
            // 公共业务字段同时平铺到单据 DTO，前端可直接使用 typed 值。
            business.fields().forEachRemaining(entry -> {
                if (!item.has(entry.getKey())) item.set(entry.getKey(), entry.getValue());
            });
        }
        appendTimestamps(item, record);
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
        if (value instanceof byte[]) return new String((byte[]) value, java.nio.charset.StandardCharsets.UTF_8);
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
        LocalDateTime dateTime;
        if (value instanceof java.sql.Timestamp) dateTime = ((java.sql.Timestamp) value).toLocalDateTime();
        else if (value instanceof LocalDateTime) dateTime = (LocalDateTime) value;
        else if (value instanceof java.util.Date) dateTime = LocalDateTime.ofInstant(((java.util.Date) value).toInstant(), java.time.ZoneId.systemDefault());
        else dateTime = LocalDateTime.parse(value.toString().replace(' ', 'T'));
        return dateTime.format(DateTimeFormatter.ofPattern(pattern));
    }

    private boolean canReadOrganizationPreapprovals(String type, Actor actor) {
        return "PREAPPROVAL".equals(type) && canReadAllPreapprovals(actor);
    }

    @Override
    public boolean canReadAllPreapprovals(Actor actor) {
        // 只认可明确配置为全部组织的在职角色，不能用无角色演示身份的范围兜底。
        return roleResolver.taskScopes(roleResolver.context(actor), actor)
                .stream().anyMatch(scope -> scope.isAll());
    }

    private void requireDocumentReadAccess(String type, String id, Map<String, Object> record, Actor actor) {
        if (record == null) throw ApiException.notFound("单据不存在");
        if (actor.organizationId().equals(stringValue(value(record, "organizationId", "organization_id")))) {
            if (isApplicant(stringValue(value(record, "applicantId", "applicant_id")), actor)) return;
            if (!"DRAFT".equals(stringValue(value(record, "status", "status")))
                    && canReadOrganizationPreapprovals(type, actor)) return;
            if (approvals.hasApprovalAccess(type, id, actor)) return;
        }
        throw new ApiException(org.springframework.http.HttpStatus.FORBIDDEN, "无权查看此单据");
    }

    private List<String> actorIds(Actor actor) {
        return roleResolver.actorIds(roleResolver.context(actor), actor);
    }

    private boolean isApplicant(String applicantId, Actor actor) {
        return applicantId != null && actorIds(actor).contains(applicantId.trim());
    }

    /** 执行业务处理；关键参数：document、actor。 */
    private void assertOwner(JsonNode document, Actor actor) {
        if (!actor.organizationId().equals(document.path("organizationId").asText())
                || !isApplicant(document.path("applicantId").asText(), actor))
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

    /** 计算单据汇总金额；启用发票校验时取发票明细合计，否则取申请金额。 */
    private BigDecimal amountFor(String formId, JsonNode formData) {
        return amountFor(invoiceCheckEnabled(formId), formData);
    }

    private BigDecimal amountFor(boolean checkInvoice, JsonNode formData) {
        if (checkInvoice) {
            JsonNode rows = invoiceRows(formData);
            BigDecimal sum = BigDecimal.ZERO;
            if (rows.isArray()) for (JsonNode row : rows) sum = sum.add(jsons.decimal(row, "amount", BigDecimal.ZERO));
            return sum;
        }
        return extractAmount(formData);
    }

    /** 是否启用发票校验：以报销表单自身配置为准。 */
    private boolean invoiceCheckEnabled(String formId) {
        JsonNode options = configs.documentOptions(formId, false);
        return options != null && options.path("needInvoice").asBoolean(false);
    }

    /** 执行业务处理；关键参数：formData。 */
    private JsonNode invoiceRows(JsonNode formData) {
        JsonNode rows = formData.path("expenseItems");
        return rows.isArray() ? rows : formData.path("invoiceItems");
    }

    /** 校验表单数据形状，表单值必须是 JSON 对象。 */
    private void validateFormDataShape(JsonNode formData) {
        if (formData == null || formData.isMissingNode() || !formData.isObject()) {
            throw ApiException.badRequest("表单数据格式不正确");
        }
    }

    /** 按表单配置校验字段类型、范围和长度；requireAll=true 时同时校验必填项（提交关卡）。 */
    private void validateFormValues(String formId, JsonNode form, JsonNode formData, boolean requireAll) {
        if (!(formData instanceof ObjectNode)) {
            if (requireAll) throw ApiException.badRequest("表单数据格式不正确");
            return;
        }
        ObjectNode values = (ObjectNode) formData;
        Set<String> checked = new HashSet<>();
        JsonNode selection = values.path("selectedFormGroupIds");
        List<JsonNode> templates = new ArrayList<>();
        for (JsonNode template : configs.templates()) {
            if (formId.equals(template.path("formId").asText())) templates.add(template);
        }
        JsonNode snapshots = values.path("selectedFormGroups");
        if (snapshots.isArray()) for (JsonNode snapshot : snapshots) {
            String snapshotId = snapshot.path("id").asText();
            if (!Java8Compat.isBlank(snapshotId)) {
                // The submitted form snapshot is authoritative for this document; the template may
                // have been renamed or edited after the applicant opened the form.
                templates.removeIf(template -> snapshotId.equals(template.path("id").asText()));
                templates.add(snapshot);
            }
        }
        if (!templates.isEmpty() && requireAll && !selection.isArray()) {
            throw ApiException.badRequest("请选择本次填写的专项");
        }
        if (!selection.isMissingNode() && !selection.isArray()) {
            throw ApiException.badRequest("专项分组选择格式不正确");
        }
        if (selection.isArray() && !templates.isEmpty()) {
            Set<String> selectedIds = new HashSet<>();
            for (JsonNode id : selection) {
                if (!id.isTextual() || Java8Compat.isBlank(id.asText())) throw ApiException.badRequest("专项分组选择格式不正确");
                selectedIds.add(id.asText());
            }
            if (requireAll && selectedIds.isEmpty()) throw ApiException.badRequest("请至少选择一个专项分组");
            Set<String> validIds = new HashSet<>();
            Set<String> legacyIds = new HashSet<>();
            Set<String> validNames = new HashSet<>();
            Set<String> selectedNames = new HashSet<>();
            for (JsonNode template : templates) {
                String id = template.path("id").asText();
                validIds.add(id);
                String name = template.path("name").asText();
                validNames.add(name);
                if (selectedIds.contains(id)) selectedNames.add(name);
            }
            // 兼容早期保存的组 ID：按分组名称映射到当前模板 ID。
            JsonNode names = values.path("selectedFormGroupNames");
            if (names.isArray()) for (JsonNode name : names) if (name.isTextual()) selectedNames.add(name.asText());
            JsonNode groups = form.path("groups");
            if (groups.isArray()) {
                for (int index = 0; index < groups.size(); index++) {
                    JsonNode group = groups.get(index);
                    String groupId = group.path("id").asText("");
                    if (Java8Compat.isBlank(groupId)) groupId = "group-" + index;
                    legacyIds.add(groupId);
                    String groupName = group.path("name").asText();
                    if (selectedIds.contains(groupId) && validNames.contains(groupName)) selectedNames.add(groupName);
                }
            }
            Set<String> unknownIds = new HashSet<>(selectedIds);
            unknownIds.removeAll(validIds);
            unknownIds.removeAll(legacyIds);
            if (!unknownIds.isEmpty()) {
                throw ApiException.badRequest("专项模板配置已变化，请重新选择");
            }
            if (!validNames.containsAll(selectedNames)) throw ApiException.badRequest("专项模板配置已变化，请重新选择");

            // 未选专项中的字段不参加必填校验；不从保存数据中删除，避免丢弃用户填写内容。
            Set<String> inactiveFields = new HashSet<>();
            if (groups.isArray()) for (JsonNode group : groups) {
                if (selectedNames.contains(group.path("name").asText())) continue;
                for (JsonNode field : group.path("fields")) {
                    String key = field.path("key").asText("");
                    if (!Java8Compat.isBlank(key) && !isApplicationAmountKey(key)) inactiveFields.add(key);
                }
            }
            checked.addAll(inactiveFields);
            validateFieldValues(form, form.path("schema").path("fields"), formData, requireAll, checked);
            for (JsonNode template : templates) {
                String name = template.path("name").asText();
                if (!selectedNames.contains(name)) continue;
                String templateId = template.path("id").asText();
                JsonNode fields = template.path("fields");
                boolean usesSnapshot = false;
                for (JsonNode snapshot : snapshots) {
                    if (templateId.equals(snapshot.path("id").asText()) && !snapshot.path("fields").isEmpty()) {
                        usesSnapshot = true;
                        break;
                    }
                }
                if (!usesSnapshot) {
                    for (JsonNode group : groups) {
                        if (name.equals(group.path("name").asText()) && !group.path("fields").isEmpty()) {
                            fields = group.path("fields");
                            break;
                        }
                    }
                }
                validateFieldValues(form, separateSpecialtyAmountFields(templateId, fields), formData, requireAll, checked);
            }
            return;
        }
        validateFieldValues(form, form.path("schema").path("fields"), formData, requireAll, checked);
        JsonNode groups = form.path("groups");
        if (groups.isArray()) {
            for (JsonNode group : groups) validateFieldValues(form, group.path("fields"), formData, requireAll, checked);
        }
    }

    private boolean isApplicationAmountKey(String key) {
        return "amount".equals(key) || "totalAmount".equals(key);
    }

    private ArrayNode separateSpecialtyAmountFields(String templateId, JsonNode fields) {
        ArrayNode result = jsons.mapper().createArrayNode();
        for (JsonNode field : fields) {
            String key = field.path("key").asText();
            if (isApplicationAmountKey(key) && field instanceof ObjectNode) {
                ObjectNode specialtyField = field.deepCopy();
                specialtyField.put("key", "specialtyBudget_" + templateId + "_" + key);
                result.add(specialtyField);
            } else {
                result.add(field);
            }
        }
        return result;
    }

    /** 逐字段校验：必填、金额、数字、下拉选项、日期和文本长度。 */
    private void validateFieldValues(JsonNode form, JsonNode fields, JsonNode formData, boolean requireAll, Set<String> checked) {
        if (fields == null || fields.isMissingNode() || (!fields.isArray() && !fields.isObject())) return;
        for (JsonNode field : fields) {
            String key = field.path("key").asText("");
            if (Java8Compat.isBlank(key) || !checked.add(key)) continue;
            JsonNode value = formData.path(key);
            boolean empty = value.isMissingNode() || value.isNull() ||
                    (value.isTextual() && Java8Compat.isBlank(value.asText())) ||
                    ((value.isArray() || value.isObject()) && value.isEmpty());
            if (empty) {
                if (requireAll && field.path("required").asBoolean(false)) {
                    throw ApiException.badRequest("请填写" + field.path("label").asText(key));
                }
                continue;
            }
            String label = field.path("label").asText(key);
            switch (field.path("type").asText("text")) {
                case "amount": validateAmountField(form, value, label); break;
                case "number": validateNumberField(value, label); break;
                case "select": validateSelectField(field, value, label); break;
                case "date": validateDateField(value, label); break;
                case "text": validateTextField(field, value, label, TEXT_MAX_LENGTH); break;
                case "textarea": validateTextField(field, value, label, TEXTAREA_MAX_LENGTH); break;
                default: break;
            }
        }
    }

    /** 金额必须是普通十进制数字，且满足 amountMin、两位小数和 decimal(18,2) 上限。 */
    private void validateAmountField(JsonNode form, JsonNode value, String label) {
        BigDecimal amount = decimalFieldValue(value, label);
        if (amount.scale() > 2) throw ApiException.badRequest(label + "最多保留两位小数");
        BigDecimal min = form.path("rules").path("amountMin").isNumber()
                ? form.path("rules").path("amountMin").decimalValue() : BigDecimal.ZERO;
        if (amount.compareTo(min) < 0) throw ApiException.badRequest(label + "不能小于" + min.stripTrailingZeros().toPlainString());
        if (amount.compareTo(AMOUNT_LIMIT) > 0) throw ApiException.badRequest(label + "不能超过" + AMOUNT_LIMIT.toPlainString());
    }

    /** 数字字段必须是非负的普通十进制数字。 */
    private void validateNumberField(JsonNode value, String label) {
        BigDecimal number = decimalFieldValue(value, label);
        if (number.signum() < 0) throw ApiException.badRequest(label + "不能为负数");
        if (number.compareTo(AMOUNT_LIMIT) > 0) throw ApiException.badRequest(label + "数值超出允许范围");
    }

    /** 下拉字段的取值必须落在配置的 options 内；动态数据源字段不做静态校验。 */
    private void validateSelectField(JsonNode field, JsonNode value, String label) {
        JsonNode options = field.path("options");
        if (!options.isArray() || options.isEmpty()) return;
        String actual = value.asText();
        for (JsonNode option : options) {
            String candidate = option.isObject()
                    ? (option.hasNonNull("value") ? option.path("value").asText() : option.path("label").asText(""))
                    : option.asText("");
            if (actual.equals(candidate)) return;
        }
        throw ApiException.badRequest(label + "取值不在可选范围内");
    }

    /** 日期字段必须是合法的 yyyy-MM-dd。 */
    private void validateDateField(JsonNode value, String label) {
        if (!value.isTextual()) throw ApiException.badRequest(label + "格式应为 yyyy-MM-dd");
        try {
            LocalDate.parse(value.asText(), DATE_FORMAT);
        } catch (DateTimeParseException exception) {
            throw ApiException.badRequest(label + "格式应为 yyyy-MM-dd");
        }
    }

    /** 文本字段必须是字符串，且不超过配置或默认长度上限。 */
    private void validateTextField(JsonNode field, JsonNode value, String label, int defaultMaxLength) {
        if (!value.isTextual()) throw ApiException.badRequest(label + "格式不正确");
        int maxLength = field.path("maxLength").isNumber() ? field.path("maxLength").asInt() : defaultMaxLength;
        if (value.asText().length() > maxLength) throw ApiException.badRequest(label + "不能超过" + maxLength + "个字符");
    }

    /** 解析普通十进制字段值，拒绝指数、空白包裹、对象和数组等异常形态。 */
    private BigDecimal decimalFieldValue(JsonNode value, String label) {
        if (!value.isNumber() && !value.isTextual()) throw ApiException.badRequest(label + "必须是数字");
        String raw = value.asText();
        if (!raw.equals(raw.trim()) || !raw.matches("-?\\d+(\\.\\d+)?")) throw ApiException.badRequest(label + "必须是数字");
        try {
            BigDecimal decimal = new BigDecimal(raw).stripTrailingZeros();
            // typed 表 DECIMAL 读回可能是 100.0000；尾随零不应触发“超过两位小数”。
            return decimal.scale() < 0 ? decimal.setScale(0) : decimal;
        } catch (NumberFormatException exception) {
            throw ApiException.badRequest(label + "必须是数字");
        }
    }

    /** 校验摘要长度，避免超出 summary varchar(500)。 */
    private void validateSummary(String summary) {
        if (summary != null && summary.length() > SUMMARY_MAX_LENGTH) {
            throw ApiException.badRequest("摘要不能超过" + SUMMARY_MAX_LENGTH + "个字符");
        }
    }

    /** 校验单据类型名称长度，避免超出 document_type_name varchar(160)。 */
    private void validateDocumentTypeName(String name) {
        if (name != null && name.length() > DOCUMENT_TYPE_NAME_MAX_LENGTH) {
            throw ApiException.badRequest("单据类型名称不能超过" + DOCUMENT_TYPE_NAME_MAX_LENGTH + "个字符");
        }
    }

    /** 校验账套存在且处于启用状态。 */
    private void validateAccountSet(String code, Actor actor) {
        if (code == null || Java8Compat.isBlank(code)) throw ApiException.badRequest("账套不能为空");
        boolean exists = accountSetService.existsEnabledAccount(code, actor);
        if (!exists) throw ApiException.badRequest("账套不存在或已停用：" + code);
    }

    /** 校验发票明细金额，防止负数和超大金额绕过申请总额校验。 */
    private void validateInvoiceRows(String formId, JsonNode formData) {
        validateInvoiceRows(invoiceCheckEnabled(formId), formData);
    }

    private void validateInvoiceRows(boolean checkInvoice, JsonNode formData) {
        if (!checkInvoice) return;
        JsonNode rows = invoiceRows(formData);
        if (!rows.isArray()) return;
        for (JsonNode row : rows) {
            JsonNode amount = row.path("amount");
            if (amount.isMissingNode() || amount.isNull() || (amount.isTextual() && Java8Compat.isBlank(amount.asText()))) continue;
            BigDecimal value = decimalFieldValue(amount, "发票明细金额");
            if (value.signum() < 0) throw ApiException.badRequest("发票明细金额不能为负数");
            if (value.scale() > 2) throw ApiException.badRequest("发票明细金额最多保留两位小数");
            if (value.compareTo(AMOUNT_LIMIT) > 0) throw ApiException.badRequest("发票明细金额超出允许范围");
        }
    }

    /** 读取表单配置；不存在或尚未初始化时返回 400 而非 503。 */
    private JsonNode requireForm(String formId) {
        requireDocumentOptions(formId);
        return resolveDraftForm(formId, null);
    }

    private JsonNode requireDocumentOptions(String formId) {
        JsonNode options = configs.documentOptions(formId, false);
        if (options == null) throw ApiException.badRequest("表单配置不存在：" + formId);
        return options;
    }

    private JsonNode resolveDraftForm(String formId, JsonNode payload) {
        long version = payload == null ? Long.MIN_VALUE : payload.path("formVersionId").asLong(Long.MIN_VALUE);
        try {
            return configs.form(formId, version == Long.MIN_VALUE ? null : version);
        } catch (ApiException exception) {
            if (exception.getStatus() == org.springframework.http.HttpStatus.SERVICE_UNAVAILABLE) {
                throw ApiException.badRequest("表单尚未配置：" + formId);
            }
            throw exception;
        }
    }

    /** 执行业务处理；关键参数：status、remaining。 */
    private String projectStatus(String status, BigDecimal remaining) {
        if ("CHANGE_PENDING".equals(status)) return "补充审批中";
        return remaining.signum() > 0 ? "进行中" : "已完成";
    }

    /** 执行业务处理；关键参数：document、formData、label、fallbackKey。 */
    private String configuredText(JsonNode document, JsonNode formData, String label, String fallbackKey) {
        JsonNode value = valueForConfiguredLabel(document, formData, label);
        return value == null || value.isNull() || Java8Compat.isBlank(value.asText()) ? jsons.text(formData, fallbackKey, "—") : value.asText();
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

    /** 校验关联事前审批单：须在提交人角色管理范围内、类型符合配置、状态有效，并校预算额度。 */
    private void validatePreapprovalAndBudget(JsonNode document, JsonNode other, boolean checkInvoice, Actor actor) {
        if (!other.path("requirePreapproval").asBoolean(false)) return;

        String preapprovalNo = jsons.text(document.path("formData"), "sourcePreapprovalId", "");
        if (Java8Compat.isBlank(preapprovalNo)) throw ApiException.badRequest("请选择已生效的关联事前审批单");
        Map<String, Object> source = mapper.findByDocumentNo("PREAPPROVAL", preapprovalNo, document.path("organizationId").asText("1"));
        if (source == null) throw ApiException.notFound("未找到对应单据");
        JsonNode sourceDocument = row(source, "PREAPPROVAL");
        ScopeContext scopeContext = roleResolver.context(actor);
        boolean[] all = new boolean[]{false};
        Set<String> managedOrgIds = new HashSet<>(roleResolver.manageableOrgIds(scopeContext, actor, all));
        if (!inManagementScope(sourceDocument, scopeContext, managedOrgIds, all[0]))
            throw ApiException.badRequest("关联的事前审批单不在当前人员的管理范围内，请重新选择");
        JsonNode allowedTypes = other.path("preapprovalFormIds");
        String sourceFormId = stringValue(value(source, "formId", "form_id"));
        // 未配置允许类型时不限制来源；配置了非空白名单后才严格按来源表单校验。
        boolean restrictAllowedTypes = allowedTypes.isArray() && !allowedTypes.isEmpty();
        boolean allowed = !restrictAllowedTypes;
        if (restrictAllowedTypes) {
            for (JsonNode allowedType : allowedTypes) {
                if (allowedType.asText().equals(sourceFormId)) {
                    allowed = true;
                    break;
                }
            }
        }
        if (!allowed) throw ApiException.badRequest("关联的事前审批类型不符合当前表单配置");
        String sourceStatus = sourceDocument.path("status").asText("");
        if (Java8Compat.isBlank(sourceStatus)) sourceStatus = stringValue(value(source, "status", "status"));
        if (sourceStatus == null) sourceStatus = "";
        if ("CHANGE_PENDING".equals(sourceStatus) && other.path("projectBudgetControl").asBoolean(false))
            throw ApiException.conflict("关联立项的补充审批处理中，请待审批通过后再提交本单");
        if (!Java8Compat.listOf("EFFECTIVE", "CHANGED", "APPROVED").contains(sourceStatus))
            throw ApiException.badRequest("请选择已生效的关联事前审批单");
        if (checkInvoice && "REIMBURSEMENT".equals(document.path("documentType").asText())) {
            validateInvoiceBudgetSpecialties(sourceDocument, invoiceRows(document.path("formData")));
        }
        if ("ADVANCE".equals(document.path("documentType").asText())) {
            mapper.lockPreapprovalByNo(document.path("organizationId").asText("1"), preapprovalNo);
            BigDecimal limit = prepaymentLimit(sourceDocument);
            List<Map<String, Object>> advances = mapper.projectAdvances(document.path("organizationId").asText("1"), preapprovalNo, null);
            String currentId = document.path("documentId").asText();
            BigDecimal alreadyCommitted = advances.stream()
                    .filter(advance -> !currentId.equals(stringValue(value(advance, "documentId", "document_id"))))
                    .map(advance -> decimalValue(value(advance, "totalAmount", "total_amount")))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal current = decimalValue(document.path("totalAmount"));
            if (current.signum() <= 0) current = amountFor(checkInvoice, document.path("formData"));
            if (limit.signum() <= 0) throw ApiException.conflict("无法读取关联立项的预付款预算，不能提交本次预付款");
            if (alreadyCommitted.add(current).subtract(limit).compareTo(new BigDecimal("0.01")) > 0)
                throw ApiException.conflict("关联立项预付款累计超出预算：已占用 " + alreadyCommitted.toPlainString()
                        + "，本次申请 " + current.toPlainString() + "，预算上限 " + limit.toPlainString());
            return;
        }
        if (!other.path("projectBudgetControl").asBoolean(false)) return;

        String organizationId = document.path("organizationId").asText("1");
        // 锁定原事前审批单，串行化同一立项下的并发提交，避免多张报销单同时占用额度导致超额。
        mapper.lockPreapprovalByNo(organizationId, preapprovalNo);
        Object total = value(source, "totalAmount", "total_amount");
        BigDecimal limit = total instanceof Number ? new BigDecimal(total.toString()) : BigDecimal.ZERO;
        if (limit.signum() <= 0) limit = extractAmount(sourceDocument.path("formData"));
        BigDecimal applied = document.path("totalAmount").decimalValue();
        if (checkInvoice) {
            JsonNode rows = invoiceRows(document.path("formData"));
            if (!rows.isArray() || rows.isEmpty()) throw ApiException.badRequest("请至少添加一条发票校验明细");
            applied = amountFor(true, document.path("formData"));
        }
        if (limit.signum() <= 0) throw ApiException.conflict("未读取到关联事前审批的立项金额，无法完成预算校验");
        // 额度需计入同一事前审批单下所有待审批或已审批完成的报销单占用，再加本次申请金额。
        String currentId = document.path("documentId").asText();
        BigDecimal committed = mapper.lockCommittedReimbursements(organizationId, preapprovalNo).stream()
                .filter(row -> !currentId.equals(stringValue(value(row, "documentId", "document_id"))))
                .map(row -> decimalValue(value(row, "totalAmount", "total_amount")))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalApplied = committed.add(applied);
        if (totalApplied.subtract(limit).compareTo(new BigDecimal("0.01")) > 0)
            throw ApiException.conflict("申请金额超出立项额度：已占用 " + committed.toPlainString() + "（含待审批及已审批报销），本次申请 "
                    + applied.toPlainString() + "，立项额度 " + limit.toPlainString() + "，请先发起立项补充审批");
    }

    private void validateInvoiceBudgetSpecialties(JsonNode source, JsonNode invoices) {
        Set<String> names = new HashSet<>();
        for (JsonNode group : specialtyGroups(source, new HashMap<>())) {
            String name = group.path("name").asText().trim();
            if (!name.isEmpty()) names.add(name);
        }
        if (names.size() <= 1) return;
        for (JsonNode invoice : invoices) {
            String name = invoice.path("projectName").asText("").trim();
            // 旧单据可能只在费用项目字段中保留了专项。
            if (name.isEmpty()) name = invoice.path("feeType").asText("").trim();
            if (EngineeringSpecialties.FORM_ID.equals(source.path("formId").asText())) {
                name = EngineeringSpecialties.title(null, name);
            }
            if (!names.contains(name)) throw ApiException.badRequest("请选择每张发票的预算归属");
        }
    }

    private void validateRequiredPreapprovalSelection(String documentType, JsonNode options, JsonNode formData) {
        if ("PREAPPROVAL".equals(documentType) || !options.path("requirePreapproval").asBoolean(false)) return;
        String selected = jsons.text(formData, "sourcePreapprovalId", "").trim();
        if (Java8Compat.isBlank(selected)) {
            throw ApiException.badRequest("已开启关联事前审批，请至少选择一项关联事前审批单");
        }
    }

    /** 事前审批单下已占用的关联报销单（待审批、已通过及后续付款/记账状态），按提交时间排序。 */
    private List<Map<String, Object>> committedBudgetDocuments(String organizationId, String preapprovalNo) {
        if (preapprovalNo == null || Java8Compat.isBlank(preapprovalNo)) return Java8Compat.listOf();
        return mapper.budgetCommittedReimbursements(organizationId, Java8Compat.listOf(preapprovalNo));
    }

    private BigDecimal sumAmounts(List<Map<String, Object>> rows) {
        return rows.stream().map(row -> decimalValue(value(row, "totalAmount", "total_amount")))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private Map<String, Object> committedBudgetSummary(Map<String, Object> row) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("documentId", value(row, "documentId", "document_id"));
        item.put("documentNo", value(row, "documentNo", "document_no"));
        item.put("summary", row.get("summary"));
        item.put("status", row.get("status"));
        item.put("totalAmount", value(row, "totalAmount", "total_amount"));
        return item;
    }

    /** 单据当前生效的立项金额：优先单据头汇总金额，缺失时取表单金额。 */
    private BigDecimal documentAmount(JsonNode document) {
        BigDecimal amount = decimalValue(document.path("totalAmount"));
        return amount.signum() > 0 ? amount : extractAmount(document.path("formData"));
    }

    private BigDecimal prepaymentLimit(JsonNode preapproval) {
        JsonNode formData = preapproval.path("formData");
        String formId = preapproval.path("formId").asText(preapproval.path("businessTypeId").asText(""));
        if ("engineering-preapproval".equals(formId)) {
            BigDecimal selectedHardBudget = specialtyBudgets(preapproval, Java8Compat.mapOf(), Java8Compat.mapOf(), BigDecimal.ZERO, BigDecimal.ZERO,
                    new HashMap<>()).stream()
                    .filter(item -> Boolean.TRUE.equals(item.get("renovation")))
                    .map(item -> (BigDecimal) item.get("budgetAmount"))
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(BigDecimal.ZERO);
            if (selectedHardBudget.signum() > 0) return selectedHardBudget;
            JsonNode selectedIds = formData.path("selectedFormGroupIds");
            JsonNode selectedNames = formData.path("selectedFormGroupNames");
            if ((selectedIds.isArray() && !selectedIds.isEmpty()) || (selectedNames.isArray() && !selectedNames.isEmpty())
                    || formData.path("selectedFormGroups").isArray() && !formData.path("selectedFormGroups").isEmpty()) {
                return BigDecimal.ZERO;
            }
            // 兼容尚未保存专项选择快照的旧工程单据。
            BigDecimal hardRenovation = decimalValue(formData.path("renovationEstimate"));
            if (hardRenovation.signum() > 0) return hardRenovation;
            // 工程预付款只能使用事前审批中实际选择的硬装专项额度。
            // 不得在缺少硬装专项时回退到立项总额，否则软装项目也会显示成硬装预算。
            return BigDecimal.ZERO;
        }
        BigDecimal amount = decimalValue(preapproval.path("totalAmount"));
        return amount.signum() > 0 ? amount : extractAmount(formData);
    }

    private Map<String, Object> advanceSummary(Map<String, Object> row) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("documentId", value(row, "documentId", "document_id"));
        item.put("documentNo", value(row, "documentNo", "document_no"));
        item.put("summary", row.get("summary"));
        item.put("status", row.get("status"));
        item.put("totalAmount", value(row, "totalAmount", "total_amount"));
        return item;
    }

    /** 单据所属部门/门店是否落在当前人员各角色管理范围内；管理范围为全部组织时不限制。 */
    private boolean inManagementScope(JsonNode document, ScopeContext context, Set<String> managedOrgIds, boolean all) {
        if (all) return true;
        String departmentId = documentDepartmentId(document, context);
        return departmentId != null && managedOrgIds.contains(departmentId);
    }

    /**
     * 解析单据所属部门/门店标识：优先取表单保存的 departmentId，其次按部门名称匹配当前账套机构树，
     * 与审批待办可见性、提交范围校验的部门口径保持一致。
     */
    private String documentDepartmentId(JsonNode document, ScopeContext context) {
        String departmentId = jsons.text(document.path("formData"), "departmentId", "").trim();
        if (!departmentId.isEmpty()) return departmentId;
        String departmentName = document.path("department").asText("").trim();
        if (departmentName.isEmpty() || context == null) return null;
        String accountSetCode = document.path("accountSetCode").asText("").trim();
        String idPrefix = accountSetCode.isEmpty() ? "" : "dept-" + accountSetCode + "-";
        String matched = null;
        for (Map.Entry<String, Department> entry : context.getDepartmentById().entrySet()) {
            Department department = entry.getValue();
            if (department == null || department.getName() == null) continue;
            if (!departmentName.equals(department.getName().trim())) continue;
            String id = entry.getKey();
            if (!idPrefix.isEmpty() && !id.startsWith(idPrefix)) continue;
            if (matched == null || id.length() < matched.length()) matched = id;
        }
        return matched;
    }
}
