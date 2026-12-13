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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Coordinates lease actions with document workflows. */
@Service
public class LeaseServiceImpl implements LeaseService {
    private final LeaseMapper mapper;
    private final DocumentService documents;
    private final Jsons jsons;

    public LeaseServiceImpl(LeaseMapper mapper, DocumentService documents, Jsons jsons) {
        this.mapper = mapper;
        this.documents = documents;
        this.jsons = jsons;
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
        int daysRemaining = daysRemaining(text(row.get("endDate")));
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
        int daysRemaining = daysRemaining(text(row.get("endDate")));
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
    private int daysRemaining(String endDate) {
        if (endDate == null || endDate.isBlank()) return 0;
        try {
            return (int) ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(endDate));
        } catch (DateTimeParseException ignored) {
            return 0;
        }
    }

    /** 合同状态：已结清优先，其余按到期天数推导。 */
    private String leaseStatus(String contractStatus, int daysRemaining) {
        if ("已结清".equals(contractStatus)) return "已结清";
        if (daysRemaining < 0) return "已到期";
        if (daysRemaining <= 7) return "7天内到期";
        if (daysRemaining <= 30) return "30天内到期";
        return "执行中";
    }

    private String text(Object value) {
        return value == null ? "" : value.toString();
    }
}
