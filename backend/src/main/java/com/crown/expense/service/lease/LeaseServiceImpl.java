/**
 * 租赁请求流程编排。
 *
 * 租赁主数据已从 feikong_resource 的 JSON 快照拆分到
 * feikong_resource_lease 及三张明细表，本服务负责把独立表组装成前端原有结构。
 */
package com.crown.expense.service.lease;

import com.crown.expense.common.ApiException;
import com.crown.expense.common.PageResult;
import com.crown.expense.common.Jsons;
import com.crown.expense.dao.resource.LeaseMapper;
import com.crown.expense.service.document.DocumentService;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Coordinates lease actions with document workflows. */
@Service
public class LeaseServiceImpl implements LeaseService {
    private static final Logger log = LoggerFactory.getLogger(LeaseServiceImpl.class);
    private final LeaseMapper mapper;
    private final DocumentService documents;
    private final Jsons jsons;

    public LeaseServiceImpl(LeaseMapper mapper, DocumentService documents, Jsons jsons) {
        this.mapper = mapper;
        this.documents = documents;
        this.jsons = jsons;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void syncApprovedPreapproval(JsonNode document, Actor actor) {
        String status = document.path("status").asText();
        if (!"PREAPPROVAL".equals(document.path("documentType").asText())
                || !List.of("EFFECTIVE", "CHANGED").contains(status)
                || !("rent-preapproval".equals(document.path("formId").asText())
                    || "rent-preapproval".equals(document.path("businessTypeId").asText()))) return;

        String documentNo = document.path("documentNo").asText();
        String leaseId = "preapproval-" + document.path("documentId").asText();
        String existingId = mapper.selectIdByPreapproval(actor.organizationId(), documentNo);
        if (existingId != null && !leaseId.equals(existingId)) {
            log.info("租房审批 {} 已关联租赁台账 {}，保留独立维护的合同", documentNo, existingId);
            return;
        }

        JsonNode data = document.path("formData");
        String summary = document.path("summary").asText();
        LocalDate startDate = date(formText(data, "rentStartDate", "startDate"));
        LocalDate endDate = date(formText(data, "rentEndDate", "endDate"));
        if (endDate == null && startDate != null) {
            int months = contractMonths(formText(data, "contractYears"));
            if (months > 0) endDate = startDate.plusMonths(months).minusDays(1);
        }

        Map<String, Object> lease = new LinkedHashMap<>();
        lease.put("leaseId", leaseId);
        lease.put("organizationId", actor.organizationId());
        String store = formText(data, "storeName", "projectName");
        lease.put("storeName", limit(store.isBlank() ? summary : store, 255));
        lease.put("lessor", limit(formText(data, "lessor", "counterpartyName"), 255));
        lease.put("address", limit(formText(data, "rentAddress", "address"), 255));
        lease.put("contractNo", limit(formText(data, "contractNo"), 64));
        lease.put("startDate", startDate);
        lease.put("endDate", endDate);
        lease.put("monthlyRent", jsons.decimal(data, "monthlyRent", BigDecimal.ZERO));
        lease.put("propertyFee", jsons.decimal(data, "monthlyPropertyFee", BigDecimal.ZERO));
        lease.put("area", jsons.decimal(data, "rentArea", null));
        lease.put("deposit", jsons.decimal(data, "deposit", BigDecimal.ZERO));
        lease.put("unitRent", jsons.decimal(data, "unitRent", null));
        lease.put("rentIncrease", limit(formText(data, "rentIncrease"), 64));
        lease.put("paymentMethod", limit(formText(data, "paymentMethod"), 32));
        lease.put("meterPower", limit(formText(data, "meterPower"), 64));
        lease.put("rentNature", limit(formText(data, "rentNature"), 32));
        lease.put("rentInvoice", limit(formText(data, "rentInvoice"), 32));
        lease.put("invoiceMethod", limit(formText(data, "rentInvoiceType", "invoiceType"), 64));
        lease.put("taxRate", limit(formText(data, "rentTaxRate", "taxRate"), 32));
        lease.put("preapprovalNo", documentNo);
        lease.put("preapprovalSummary", limit(summary, 255));
        lease.put("accountSetCode", document.path("accountSetCode").asText());
        lease.put("department", limit(formText(data, "rentDepartment", "department"), 160));
        lease.put("negotiator", limit(formText(data, "negotiator"), 128));
        lease.put("departmentManager", limit(formText(data, "departmentManager"), 128));
        lease.put("signDate", date(formText(data, "contractSignDate", "signDate")));
        lease.put("remark", limit(formText(data, "rentRemark", "remark"), 1000));
        lease.put("actorId", actor.id());
        mapper.upsertApprovedLease(lease);
        log.info("租房审批 {} 已同步至租赁台账 {}", documentNo, leaseId);
    }

    private String formText(JsonNode data, String... keys) {
        for (String key : keys) {
            String value = data.path(key).asText("").trim();
            if (!value.isEmpty()) return value;
        }
        return "";
    }

    private String limit(String value, int maxLength) {
        int length = value.codePointCount(0, value.length());
        return length <= maxLength ? value : value.substring(0, value.offsetByCodePoints(0, maxLength));
    }

    private LocalDate date(String value) {
        if (value.isEmpty()) return null;
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    private int contractMonths(String years) {
        return switch (years) {
            case "半年", "6个月", "0.5", "0.5年" -> 6;
            case "一年", "1", "1年" -> 12;
            case "两年", "二年", "2", "2年" -> 24;
            case "三年", "3", "3年" -> 36;
            default -> 0;
        };
    }

    /** 查询数据；关键参数：actor。 */
    public List<JsonNode> list(Actor actor) {
        return toJsonList(mapper.selectAll(actor.organizationId()), actor.organizationId());
    }

    public PageResult<JsonNode> page(int pageNum, int pageSize, String store, String lessor, String invoice,
                                     String contractNo, String status, String range, Actor actor) {
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        long offset = (long) (safePage - 1) * safeSize;
        List<Map<String, Object>> records = mapper.page(actor.organizationId(), store, lessor, invoice, contractNo,
                status, range, safeSize, offset);
        long total = records.isEmpty() ? 0 : ((Number) records.get(0).get("totalCount")).longValue();
        List<JsonNode> rows = records.stream().map(this::toListJson).toList();
        return new PageResult<>(safePage, safeSize, total, rows);
    }

    private JsonNode toListJson(Map<String, Object> row) {
        ObjectNode item = jsons.fromMap(row);
        item.remove("totalCount");
        item.set("prepayments", jsons.mapper().createArrayNode());
        item.set("historyContracts", jsons.mapper().createArrayNode());
        item.set("files", jsons.mapper().createArrayNode());
        item.set("renewals", jsons.mapper().createArrayNode());
        item.set("invoiceProcesses", jsons.mapper().createArrayNode());
        Integer daysRemaining = daysRemaining(text(row.get("endDate")));
        item.put("daysRemaining", daysRemaining);
        item.put("status", leaseStatus(text(row.get("contractStatus")), daysRemaining));
        return item;
    }

    /** 查询数据；关键参数：id、actor。 */
    public JsonNode get(String id, Actor actor) {
        Map<String, Object> row = mapper.selectOne(actor.organizationId(), id);
        if (row == null) throw ApiException.notFound("租赁记录不存在");
        return toJsonList(List.of(row), actor.organizationId()).get(0);
    }

    @Transactional
    /** 执行业务处理；关键参数：id、body、actor。 */
    public JsonNode renewal(String id, JsonNode body, Actor actor) {
        JsonNode lease = get(id, actor);
        ObjectNode formData = jsons.object(body.path("renewal"));
        String storeName = jsons.text(lease, "storeName", jsons.text(lease, "name", "门店"));
        formData.put("summary", storeName + "租赁续租");
        formData.put("businessTypeName", "租金预付款申请单");
        formData.put("department", jsons.text(lease, "department", jsons.text(lease, "dept", "")));
        if (!formData.hasNonNull("sourcePreapprovalId")) formData.put("sourcePreapprovalId", jsons.text(lease, "preapprovalNo", ""));
        ObjectNode payload = jsons.mapper().createObjectNode(); payload.put("summary", formData.path("summary").asText());
        payload.put("formId", "rent-advance"); payload.put("businessTypeId", "rent-advance");
        payload.put("accountSetCode", jsons.text(lease, "accountSetCode", jsons.text(lease, "accountCode", "SET-04")));
        payload.set("formData", formData);
        return documents.create("ADVANCE", payload, actor);
    }

    @Transactional
    /** 执行业务处理；关键参数：id、body、actor。 */
    public JsonNode invoiceProcess(String id, JsonNode body, Actor actor) {
        JsonNode lease = get(id, actor);
        String prepaymentNo = jsons.text(body, "prepaymentDocumentNo", "");
        if (prepaymentNo.isBlank()) throw ApiException.badRequest("请选择关联预付款单");
        JsonNode prepayment = documents.findByDocumentNo("ADVANCE", prepaymentNo, actor.organizationId());
        ObjectNode formData = jsons.mapper().createObjectNode();
        String storeName = jsons.text(lease, "storeName", jsons.text(lease, "name", "门店"));
        formData.put("summary", storeName + "租金发票回收"); formData.put("businessTypeName", "租金回票");
        formData.put("department", jsons.text(lease, "department", jsons.text(lease, "dept", "")));
        formData.put("sourcePreapprovalId", prepayment.path("formData").path("sourcePreapprovalId").asText(""));
        formData.put("sourceAdvanceDocumentNo", prepaymentNo);
        formData.put("invoicePeriod", ""); formData.put("expectedInvoiceCount", 1);
        formData.put("prepaymentAmount", prepayment.path("totalAmount").decimalValue());
        formData.put("amount", prepayment.path("totalAmount").decimalValue());
        ObjectNode payload = jsons.mapper().createObjectNode(); payload.put("summary", formData.path("summary").asText());
        payload.put("formId", "rent-invoice"); payload.put("businessTypeId", "rent-invoice");
        payload.put("accountSetCode", prepayment.path("accountSetCode").asText(jsons.text(lease, "accountSetCode", "SET-04")));
        payload.set("formData", formData);
        return documents.create("REIMBURSEMENT", payload, actor);
    }

    /** 批量查询明细并组装为前端原 JSON 结构。 */
    private List<JsonNode> toJsonList(List<Map<String, Object>> rows, String organizationId) {
        if (rows.isEmpty()) return List.of();
        List<String> leaseIds = rows.stream().map(row -> text(row.get("id"))).toList();
        Map<String, List<Map<String, Object>>> prepayments = groupByLease(mapper.selectPrepayments(organizationId, leaseIds));
        Map<String, List<Map<String, Object>>> historyContracts = groupByLease(mapper.selectHistoryContracts(organizationId, leaseIds));
        Map<String, List<Map<String, Object>>> files = groupByLease(mapper.selectFiles(organizationId, leaseIds));
        List<JsonNode> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String leaseId = text(row.get("id"));
            result.add(toJson(row, prepayments.get(leaseId), historyContracts.get(leaseId), files.get(leaseId)));
        }
        return result;
    }

    /** 组装单条租赁记录，保持前端字段名不变。 */
    private JsonNode toJson(Map<String, Object> row, List<Map<String, Object>> prepayments,
                            List<Map<String, Object>> historyContracts, List<Map<String, Object>> files) {
        ObjectNode item = jsons.fromMap(row);
        item.set("prepayments", childArray(prepayments));
        item.set("historyContracts", childArray(historyContracts));
        ArrayNode fileArray = jsons.mapper().createArrayNode();
        if (files != null) {
            for (Map<String, Object> file : files) fileArray.add(text(file.get("fileName")));
        }
        item.set("files", fileArray);
        item.set("renewals", jsons.mapper().createArrayNode());
        item.set("invoiceProcesses", jsons.mapper().createArrayNode());
        Integer daysRemaining = daysRemaining(text(row.get("endDate")));
        item.put("daysRemaining", daysRemaining);
        item.put("status", leaseStatus(text(row.get("contractStatus")), daysRemaining));
        return item;
    }

    /** 明细行转 JSON，并去掉仅用于分组的外键。 */
    private ArrayNode childArray(List<Map<String, Object>> rows) {
        ArrayNode array = jsons.mapper().createArrayNode();
        if (rows == null) return array;
        for (Map<String, Object> row : rows) {
            ObjectNode item = jsons.fromMap(row);
            item.remove("leaseId");
            array.add(item);
        }
        return array;
    }

    private Map<String, List<Map<String, Object>>> groupByLease(List<Map<String, Object>> rows) {
        Map<String, List<Map<String, Object>>> grouped = new HashMap<>();
        for (Map<String, Object> row : rows) {
            grouped.computeIfAbsent(text(row.get("leaseId")), ignored -> new ArrayList<>()).add(row);
        }
        return grouped;
    }

    /** 剩余天数：与前端一致，按自然日计算。 */
    private Integer daysRemaining(String endDate) {
        LocalDate end = date(endDate);
        return end == null ? null : (int) ChronoUnit.DAYS.between(LocalDate.now(), end);
    }

    /** 合同状态：已结清优先，其余按到期天数推导。 */
    private String leaseStatus(String contractStatus, Integer daysRemaining) {
        if ("已结清".equals(contractStatus)) return "已结清";
        if (daysRemaining == null) return "待补充租期";
        if (daysRemaining < 0) return "已到期";
        if (daysRemaining <= 7) return "7天内到期";
        if (daysRemaining <= 30) return "30天内到期";
        return "执行中";
    }

    private String text(Object value) {
        return value == null ? "" : value.toString();
    }
}
