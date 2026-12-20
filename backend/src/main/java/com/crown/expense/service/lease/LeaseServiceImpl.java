/**
 * 租赁请求流程编排。
 *
 * 租赁主数据已从 feikong_resource 的 JSON 快照拆分到
 * 租赁主数据及预付款、历史合同明细由本服务组装为前端结构。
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
import java.math.RoundingMode;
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
        LocalDate startDate = date(leaseField(document, List.of("rentStartDate", "startDate", "businessStartDate"),
                List.of("交接及租金起计日", "租赁开始日期", "合同起始日期", "起租日期")));
        LocalDate endDate = date(leaseField(document, List.of("rentEndDate", "endDate", "businessEndDate"),
                List.of("合同到期日", "合同结束日期", "租赁结束日期", "租赁到期日")));
        if (endDate == null && startDate != null) {
            int months = contractMonths(leaseField(document, List.of("contractYears", "rentTerm", "contractTerm"),
                    List.of("合同年限", "租赁期限", "合同期限")));
            if (months > 0) endDate = startDate.plusMonths(months).minusDays(1);
        }

        Map<String, Object> lease = new LinkedHashMap<>();
        lease.put("leaseId", leaseId);
        lease.put("organizationId", actor.organizationId());
        String store = leaseField(document, List.of("storeName", "projectName", "rentStore"), List.of("所属门店", "门店名称"));
        if (store.isBlank()) store = document.path("department").asText("").trim();
        lease.put("storeName", limit(store, 255));
        lease.put("lessor", limit(leaseField(document, List.of("lessor", "counterpartyName"), List.of("出租方名称", "出租方")), 255));
        lease.put("address", limit(leaseField(document, List.of("rentAddress", "address"), List.of("租赁地址", "房屋地址", "地址")), 255));
        lease.put("contractNo", limit(leaseField(document, List.of("contractNo"), List.of("合同编号")), 64));
        lease.put("startDate", startDate);
        lease.put("endDate", endDate);
        lease.put("monthlyRent", decimalField(document, List.of("monthlyRent", "dormMonthlyRent"), List.of("月租金")));
        lease.put("propertyFee", jsons.decimal(data, "monthlyPropertyFee", BigDecimal.ZERO));
        lease.put("area", jsons.decimal(data, "rentArea", null));
        lease.put("deposit", jsons.decimal(data, "deposit", BigDecimal.ZERO));
        lease.put("unitRent", jsons.decimal(data, "unitRent", null));
        lease.put("rentIncrease", limit(formText(data, "rentIncrease"), 64));
        lease.put("paymentMethod", limit(leaseField(document, List.of("paymentMethod", "rentPaymentMethod", "paymentCycle"),
                List.of("租金支付方式", "付款周期", "支付周期")), 32));
        lease.put("meterPower", limit(formText(data, "meterPower"), 64));
        lease.put("rentNature", limit(formText(data, "rentNature"), 32));
        lease.put("rentInvoice", limit(formText(data, "rentInvoice"), 32));
        lease.put("invoiceMethod", limit(formText(data, "rentInvoiceType", "invoiceType"), 64));
        lease.put("taxRate", limit(formText(data, "rentTaxRate", "taxRate"), 32));
        lease.put("preapprovalNo", documentNo);
        lease.put("preapprovalSummary", limit(summary, 255));
        lease.put("accountSetCode", document.path("accountSetCode").asText());
        String department = formText(data, "rentDepartment", "department");
        lease.put("department", limit(department.isBlank() ? document.path("department").asText("").trim() : department, 160));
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

    /** Read rent values from stable keys first, then from the submitted form snapshot by field label. */
    private String leaseField(JsonNode document, List<String> keys, List<String> labelHints) {
        JsonNode formData = document.path("formData");
        JsonNode business = document.path("business");
        for (String key : keys) {
            String value = textValue(formData.path(key));
            if (!value.isBlank()) return value;
            value = textValue(business.path(key));
            if (!value.isBlank()) return value;
            value = textValue(document.path(key));
            if (!value.isBlank()) return value;
        }
        JsonNode groups = formData.path("selectedFormGroups");
        if (groups.isArray()) {
            for (JsonNode group : groups) {
                JsonNode fields = group.path("fields");
                if (!fields.isArray()) continue;
                for (JsonNode field : fields) {
                    String label = field.path("label").asText(field.path("fieldLabel").asText("")).trim();
                    if (labelHints.stream().noneMatch(label::contains)) continue;
                    String key = field.path("key").asText(field.path("fieldKey").asText("")).trim();
                    String value = textValue(formData.path(key));
                    if (!value.isBlank()) return value;
                }
            }
        }
        return "";
    }

    private String textValue(JsonNode value) {
        return value == null || value.isMissingNode() || value.isNull() ? "" : value.asText("").trim();
    }

    private BigDecimal decimalField(JsonNode document, List<String> keys, List<String> labelHints) {
        String value = leaseField(document, keys, labelHints).replace(",", "");
        if (value.isBlank()) return BigDecimal.ZERO;
        try { return new BigDecimal(value); }
        catch (NumberFormatException ignored) { return BigDecimal.ZERO; }
    }

    private String limit(String value, int maxLength) {
        int length = value.codePointCount(0, value.length());
        return length <= maxLength ? value : value.substring(0, value.offsetByCodePoints(0, maxLength));
    }

    private LocalDate date(String value) {
        if (value.isEmpty()) return null;
        try {
            String normalized = value.trim().replace('/', '-');
            if (normalized.length() >= 10) normalized = normalized.substring(0, 10);
            return LocalDate.parse(normalized);
        } catch (DateTimeParseException ignored) {
            return null;
        }
    }

    private int contractMonths(String years) {
        String normalized = years == null ? "" : years.trim().replace(" ", "");
        return switch (normalized) {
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
        Integer daysRemaining = daysRemaining(text(row.get("endDate")));
        item.put("daysRemaining", daysRemaining);
        item.put("status", leaseStatus(text(row.get("contractStatus")), daysRemaining));
        return item;
    }

    /** 查询数据；关键参数：id、actor。 */
    public JsonNode get(String id, Actor actor) {
        Map<String, Object> row = mapper.selectOne(actor.organizationId(), id);
        if (row == null) throw ApiException.notFound("租赁记录不存在");
        String preapprovalNo = text(row.get("preapprovalNo"));
        if (!preapprovalNo.isBlank()) {
            try {
                JsonNode source = documents.findByDocumentNo("PREAPPROVAL", preapprovalNo, actor.organizationId());
                fillLeaseGapsFromPreapproval(row, source);
                row.put("preapprovalFormId", source.path("formId").asText(""));
                row.put("preapprovalFormVersionId", source.path("formVersionId").asInt(1));
                row.put("preapprovalFormData", source.path("formData").deepCopy());
            } catch (ApiException missingSource) {
                if (missingSource.getStatus().value() != 404) throw missingSource;
                log.warn("租赁记录 {} 关联的事前审批单 {} 不存在，详情使用台账快照展示", id, preapprovalNo);
            }
        }
        return toJsonList(List.of(row), actor.organizationId()).get(0);
    }

    private void fillLeaseGapsFromPreapproval(Map<String, Object> lease, JsonNode source) {
        putIfMissing(lease, "startDate", leaseField(source, List.of("rentStartDate", "startDate", "businessStartDate"),
                List.of("交接及租金起计日", "租赁开始日期", "合同起始日期", "起租日期")));
        String end = leaseField(source, List.of("rentEndDate", "endDate", "businessEndDate"),
                List.of("合同到期日", "合同结束日期", "租赁结束日期", "租赁到期日"));
        if (end.isBlank()) {
            LocalDate startDate = date(text(lease.get("startDate")));
            int months = contractMonths(leaseField(source, List.of("contractYears", "rentTerm", "contractTerm"),
                    List.of("合同年限", "租赁期限", "合同期限")));
            if (startDate != null && months > 0) end = startDate.plusMonths(months).minusDays(1).toString();
        }
        putIfMissing(lease, "endDate", end);
        putIfMissing(lease, "monthlyRent", decimalField(source, List.of("monthlyRent", "dormMonthlyRent"), List.of("月租金")));
        putIfMissing(lease, "paymentMethod", leaseField(source, List.of("paymentMethod", "rentPaymentMethod", "paymentCycle"),
                List.of("租金支付方式", "付款周期", "支付周期")));
        putIfMissing(lease, "lessor", leaseField(source, List.of("lessor", "counterpartyName"), List.of("出租方名称", "出租方")));
        putIfMissing(lease, "address", leaseField(source, List.of("rentAddress", "address"), List.of("租赁地址", "房屋地址", "地址")));
        putIfMissing(lease, "contractNo", leaseField(source, List.of("contractNo"), List.of("合同编号")));
    }

    private void putIfMissing(Map<String, Object> target, String key, Object value) {
        Object current = target.get(key);
        if (current != null && !current.toString().isBlank() && !(current instanceof Number number && number.doubleValue() == 0d)) return;
        if (value != null && !value.toString().isBlank()) target.put(key, value);
    }

    @Override
    public JsonNode renewalPreview(String id, Actor actor) {
        return nextInstallment(leaseForRenewal(id, actor), actor);
    }

    @Override
    public List<JsonNode> paymentReminders(Actor actor) {
        List<Map<String, Object>> leases = mapper.selectAll(actor.organizationId());
        if (leases.isEmpty()) return List.of();
        List<String> preapprovalNos = leases.stream().map(row -> text(row.get("preapprovalNo")))
                .filter(value -> !value.isBlank()).distinct().toList();
        Map<String, JsonNode> progressByPreapproval = new HashMap<>();
        if (!preapprovalNos.isEmpty()) {
            for (Map<String, Object> row : mapper.advanceProgressByPreapprovals(actor.organizationId(), preapprovalNos)) {
                progressByPreapproval.put(text(row.get("preapprovalNo")), jsons.fromMap(row));
            }
        }

        LocalDate today = LocalDate.now();
        List<JsonNode> reminders = new ArrayList<>();
        for (Map<String, Object> leaseRow : leases) {
            if ("已结清".equals(text(leaseRow.get("contractStatus")))) continue;
            String preapprovalNo = text(leaseRow.get("preapprovalNo"));
            if (preapprovalNo.isBlank()) continue;
            JsonNode progress = progressByPreapproval.getOrDefault(preapprovalNo, jsons.mapper().createObjectNode());
            if (progress.path("draftCount").asLong() > 0) continue;

            JsonNode lease = jsons.fromMap(leaseRow);
            LocalDate start = date(lease.path("startDate").asText(""));
            LocalDate end = date(lease.path("endDate").asText(""));
            BigDecimal rent = jsons.decimal(lease, "monthlyRent", BigDecimal.ZERO);
            String paymentMethod = lease.path("paymentMethod").asText("").trim();
            int cycle = paymentCycleMonths(paymentMethod);
            if (start == null || end == null || rent.signum() <= 0 || cycle <= 0) {
                try {
                    JsonNode source = documents.findByDocumentNo("PREAPPROVAL", preapprovalNo, actor.organizationId());
                    fillLeaseGapsFromPreapproval(leaseRow, source);
                    lease = jsons.fromMap(leaseRow);
                    start = date(lease.path("startDate").asText(""));
                    end = date(lease.path("endDate").asText(""));
                    rent = jsons.decimal(lease, "monthlyRent", BigDecimal.ZERO);
                    paymentMethod = lease.path("paymentMethod").asText("").trim();
                    cycle = paymentCycleMonths(paymentMethod);
                } catch (ApiException missingSource) {
                    if (missingSource.getStatus().value() != 404) throw missingSource;
                    continue;
                }
            }
            if (start == null || end == null || end.isBefore(start) || rent.signum() <= 0 || cycle <= 0) continue;
            BigDecimal committed = jsons.decimal(progress, "committedAmount", BigDecimal.ZERO)
                    .max(jsons.decimal(lease, "historicalPaidAmount", BigDecimal.ZERO));
            ObjectNode next = findNextInstallment(start, end, rent, cycle, committed);
            if (next == null) continue;
            LocalDate dueDate = date(next.path("periodStart").asText(""));
            long daysUntilDue = dueDate == null ? Long.MAX_VALUE : ChronoUnit.DAYS.between(today, dueDate);
            if (daysUntilDue > 30) continue;

            String stage = daysUntilDue > 15 ? "MONTH" : daysUntilDue > 7 ? "HALF_MONTH" : "WEEK";
            ObjectNode reminder = jsons.mapper().createObjectNode();
            reminder.put("leaseId", text(leaseRow.get("id")));
            reminder.put("storeName", text(leaseRow.get("storeName")));
            reminder.put("address", text(leaseRow.get("address")));
            reminder.put("contractNo", text(leaseRow.get("contractNo")));
            reminder.put("sourcePreapprovalId", preapprovalNo);
            reminder.put("paymentMethod", paymentMethod);
            reminder.put("periodStart", next.path("periodStart").asText());
            reminder.put("periodEnd", next.path("periodEnd").asText());
            reminder.put("dueDate", next.path("periodStart").asText());
            reminder.put("amount", next.path("amount").decimalValue());
            reminder.put("daysUntilDue", daysUntilDue);
            reminder.put("stage", stage);
            reminders.add(reminder);
        }
        reminders.sort((left, right) -> Long.compare(left.path("daysUntilDue").asLong(), right.path("daysUntilDue").asLong()));
        return reminders;
    }

    private ObjectNode findNextInstallment(LocalDate start, LocalDate end, BigDecimal rent, int cycle, BigDecimal committed) {
        LocalDate contractEnd = end.plusDays(1);
        for (int offset = 0; start.plusMonths(offset).isBefore(contractEnd); offset += cycle) {
            LocalDate periodStart = start.plusMonths(offset);
            LocalDate periodEnd = start.plusMonths(offset + cycle);
            if (periodEnd.isAfter(contractEnd)) periodEnd = contractEnd;
            BigDecimal installment = BigDecimal.ZERO;
            for (int month = offset; start.plusMonths(month).isBefore(periodEnd); month++) {
                LocalDate monthStart = start.plusMonths(month);
                LocalDate monthEnd = start.plusMonths(month + 1);
                installment = installment.add(monthEnd.isAfter(periodEnd)
                        ? rent.multiply(BigDecimal.valueOf(ChronoUnit.DAYS.between(monthStart, periodEnd)))
                              .divide(BigDecimal.valueOf(ChronoUnit.DAYS.between(monthStart, monthEnd)), 2, RoundingMode.HALF_UP)
                        : rent);
            }
            if (committed.compareTo(installment) < 0) {
                ObjectNode result = jsons.mapper().createObjectNode();
                result.put("periodStart", periodStart.toString());
                result.put("periodEnd", periodEnd.minusDays(1).toString());
                result.put("amount", installment.subtract(committed));
                return result;
            }
            committed = committed.subtract(installment);
        }
        return null;
    }

    private JsonNode leaseForRenewal(String id, Actor actor) {
        Map<String, Object> row = mapper.selectOne(actor.organizationId(), id);
        if (row == null) throw ApiException.notFound("租赁记录不存在");
        return jsons.fromMap(row);
    }

    private ObjectNode nextInstallment(JsonNode lease, Actor actor) {
        if ("已结清".equals(lease.path("contractStatus").asText())) throw ApiException.conflict("该合同已结清");
        String sourceNo = lease.path("preapprovalNo").asText("").trim();
        if (sourceNo.isEmpty()) throw ApiException.badRequest("该租赁记录未关联原事前审批单");
        JsonNode source = documents.findByDocumentNo("PREAPPROVAL", sourceNo, actor.organizationId());
        if (!"rent-preapproval".equals(source.path("formId").asText())
                || !List.of("EFFECTIVE", "CHANGED", "APPROVED").contains(source.path("status").asText())) {
            throw ApiException.conflict("原租房事前审批单尚未生效，无法发起预付款");
        }
        LocalDate start = date(firstText(lease.path("startDate").asText(""),
                leaseField(source, List.of("rentStartDate", "startDate", "businessStartDate"),
                        List.of("交接及租金起计日", "租赁开始日期", "合同起始日期", "起租日期"))));
        LocalDate end = date(firstText(lease.path("endDate").asText(""),
                leaseField(source, List.of("rentEndDate", "endDate", "businessEndDate"),
                        List.of("合同到期日", "合同结束日期", "租赁结束日期", "租赁到期日"))));
        if (end == null && start != null) {
            int months = contractMonths(leaseField(source, List.of("contractYears", "rentTerm", "contractTerm"),
                    List.of("合同年限", "租赁期限", "合同期限")));
            if (months > 0) end = start.plusMonths(months).minusDays(1);
        }
        BigDecimal rent = jsons.decimal(lease, "monthlyRent", BigDecimal.ZERO);
        if (rent.signum() <= 0) rent = decimalField(source, List.of("monthlyRent", "dormMonthlyRent"), List.of("月租金"));
        String paymentMethod = firstText(lease.path("paymentMethod").asText(""),
                leaseField(source, List.of("paymentMethod", "rentPaymentMethod", "paymentCycle"),
                        List.of("租金支付方式", "付款周期", "支付周期")));
        int cycle = paymentCycleMonths(paymentMethod);
        if (start == null || end == null || end.isBefore(start) || rent.signum() <= 0 || cycle <= 0) {
            throw ApiException.badRequest("请先补齐合同起止日期、月租金和付款周期");
        }

        JsonNode progress = jsons.fromMap(mapper.advanceProgress(actor.organizationId(), sourceNo));
        if (progress.path("draftCount").asLong() > 0) {
            throw ApiException.conflict("原事前审批已有租金预付款草稿，请先处理该草稿");
        }
        BigDecimal committed = jsons.decimal(progress, "committedAmount", BigDecimal.ZERO)
                .max(jsons.decimal(lease, "historicalPaidAmount", BigDecimal.ZERO));
        LocalDate contractEnd = end.plusDays(1);
        // 从原合同起算日划分期次，已有预付不足一期时只补齐该期。
        for (int offset = 0; start.plusMonths(offset).isBefore(contractEnd); offset += cycle) {
            LocalDate periodStart = start.plusMonths(offset);
            LocalDate periodEnd = start.plusMonths(offset + cycle);
            if (periodEnd.isAfter(contractEnd)) periodEnd = contractEnd;
            BigDecimal installment = BigDecimal.ZERO;
            for (int month = offset; start.plusMonths(month).isBefore(periodEnd); month++) {
                LocalDate monthStart = start.plusMonths(month);
                LocalDate monthEnd = start.plusMonths(month + 1);
                installment = installment.add(monthEnd.isAfter(periodEnd)
                        ? rent.multiply(BigDecimal.valueOf(ChronoUnit.DAYS.between(monthStart, periodEnd)))
                              .divide(BigDecimal.valueOf(ChronoUnit.DAYS.between(monthStart, monthEnd)), 2, RoundingMode.HALF_UP)
                        : rent);
            }
            if (committed.compareTo(installment) < 0) {
                ObjectNode result = jsons.mapper().createObjectNode();
                result.put("sourcePreapprovalId", sourceNo);
                result.put("periodStart", periodStart.toString());
                result.put("periodEnd", periodEnd.minusDays(1).toString());
                result.put("paymentMethod", paymentMethod);
                result.put("amount", installment.subtract(committed));
                return result;
            }
            committed = committed.subtract(installment);
        }
        throw ApiException.conflict("原合同各期租金均已申请，已无剩余预付期间");
    }

    private int paymentCycleMonths(String method) {
        return switch (method) {
            case "月付", "每月一付" -> 1;
            case "季付", "季度付", "按季付", "每季一付" -> 3;
            case "半年付", "半年一付" -> 6;
            case "年付", "按年付", "一年一付" -> 12;
            default -> paymentCycleFromText(method);
        };
    }

    private int paymentCycleFromText(String method) {
        String normalized = method == null ? "" : method.trim().replace(" ", "");
        if (normalized.contains("季度") || normalized.contains("季付")) return 3;
        if (normalized.contains("半年")) return 6;
        if (normalized.contains("年度") || normalized.contains("年付") || normalized.contains("每年") || normalized.contains("按年")) return 12;
        if (normalized.equals("每月") || normalized.equals("按月") || normalized.contains("月付")) return 1;
        var match = java.util.regex.Pattern.compile("^(?:每)?([0-9]{1,2}|一|二|两|三|四|六|十二)个?月(?:一付|付一次|付|付款|支付|支付一次)?$").matcher(normalized);
        if (!match.matches()) return 0;
        return switch (match.group(1)) {
            case "一" -> 1; case "二", "两" -> 2; case "三" -> 3; case "四" -> 4;
            case "六" -> 6; case "十二" -> 12;
            default -> Integer.parseInt(match.group(1));
        };
    }

    private String firstText(String first, String second) {
        return first == null || first.isBlank() ? (second == null ? "" : second.trim()) : first.trim();
    }

    @Override
    @Transactional
    public JsonNode renewal(String id, JsonNode body, Actor actor) {
        if (mapper.lockLease(actor.organizationId(), id) == null) throw ApiException.notFound("租赁记录不存在");
        JsonNode lease = leaseForRenewal(id, actor);
        ObjectNode installment = nextInstallment(lease, actor);
        String start = installment.path("periodStart").asText();
        String end = installment.path("periodEnd").asText();
        BigDecimal amount = installment.path("amount").decimalValue();
        if (!start.equals(body.path("periodStart").asText()) || !end.equals(body.path("periodEnd").asText())
                || amount.compareTo(jsons.decimal(body, "amount", BigDecimal.ZERO)) != 0) {
            throw ApiException.conflict("本期预付款信息已变化，请重新打开续租确认");
        }
        String storeName = lease.path("storeName").asText("门店");
        String summary = storeName + "租金预付（" + start + " 至 " + end + "）";
        ObjectNode formData = jsons.mapper().createObjectNode();
        JsonNode source = documents.findByDocumentNo("PREAPPROVAL", lease.path("preapprovalNo").asText(), actor.organizationId());
        JsonNode sourceData = source.path("formData");
        sourceData.fields().forEachRemaining(entry -> {
            String key = entry.getKey();
            JsonNode value = entry.getValue();
            if (value.isValueNode() && !List.of("selectedFormGroupIds", "selectedFormGroupNames", "summary", "amount",
                    "sourcePreapprovalId", "businessTypeName").contains(key)) formData.set(key, value.deepCopy());
        });
        formData.put("summary", summary);
        formData.put("businessTypeName", "租金预付款申请单");
        formData.put("department", lease.path("department").asText(""));
        formData.put("sourcePreapprovalId", installment.path("sourcePreapprovalId").asText());
        formData.put("expenseItem", "支付 " + start + " 至 " + end + " 租金");
        formData.put("expectedPaymentDate", start);
        formData.put("amount", amount);
        formData.put("renewalStartDate", start);
        formData.put("renewalEndDate", end);
        ObjectNode payload = jsons.mapper().createObjectNode();
        payload.put("summary", summary);
        payload.put("formId", "rent-advance");
        payload.put("businessTypeId", "rent-advance");
        payload.put("accountSetCode", lease.path("accountSetCode").asText(""));
        payload.set("formData", formData);
        return documents.create("ADVANCE", payload, actor);
    }

    @Transactional
    /** 执行业务处理；关键参数：id、body、actor。 */
    public JsonNode invoiceProcess(String id, JsonNode body, Actor actor) {
        JsonNode lease = get(id, actor);
        if (lease.path("expectedInvoiceCount").asInt() <= lease.path("returnedInvoiceCount").asInt()) {
            throw ApiException.conflict("该租赁记录没有待回收的发票");
        }
        String prepaymentNo = jsons.text(body, "prepaymentDocumentNo", "");
        if (prepaymentNo.isBlank()) throw ApiException.badRequest("请选择关联预付款单");
        boolean eligible = false;
        for (JsonNode payment : lease.path("prepayments")) {
            if (prepaymentNo.equals(payment.path("documentNo").asText())
                    && List.of("已付款", "已核销", "APPROVED", "PAID", "COMPLETED", "ACCOUNTED")
                           .contains(payment.path("status").asText())) {
                eligible = true;
                break;
            }
        }
        if (!eligible) throw ApiException.badRequest("请选择该租赁记录下已通过的预付款单");
        JsonNode prepayment = documents.findByDocumentNo("ADVANCE", prepaymentNo, actor.organizationId());
        ObjectNode formData = jsons.mapper().createObjectNode();
        String storeName = jsons.text(lease, "storeName", jsons.text(lease, "name", "门店"));
        formData.put("summary", storeName + "租金发票回收"); formData.put("businessTypeName", "租金回票");
        formData.put("department", jsons.text(lease, "department", jsons.text(lease, "dept", "")));
        formData.put("sourcePreapprovalId", lease.path("preapprovalNo").asText(""));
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
        List<Map<String, Object>> prepaymentRows;
        boolean legacyPrepaymentUnavailable = false;
        try {
            prepaymentRows = mapper.selectPrepayments(organizationId, leaseIds);
        } catch (RuntimeException legacyQueryFailure) {
            log.warn("Legacy lease prepayment query failed. Falling back to approval documents for {} leases.", leaseIds.size(), legacyQueryFailure);
            prepaymentRows = mapper.selectDocumentPrepayments(organizationId, leaseIds);
            legacyPrepaymentUnavailable = true;
        }
        Map<String, List<Map<String, Object>>> prepayments = groupByLease(prepaymentRows);
        List<Map<String, Object>> historyRows;
        boolean historyUnavailable = false;
        try {
            historyRows = mapper.selectHistoryContracts(organizationId, leaseIds);
        } catch (RuntimeException historyQueryFailure) {
            log.warn("Lease history query failed. Returning current contracts without history for {} leases.", leaseIds.size(), historyQueryFailure);
            historyRows = List.of();
            historyUnavailable = true;
        }
        Map<String, List<Map<String, Object>>> historyContracts = groupByLease(historyRows);
        List<JsonNode> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            String leaseId = text(row.get("id"));
            result.add(toJson(row, prepayments.get(leaseId), historyContracts.get(leaseId),
                    legacyPrepaymentUnavailable, historyUnavailable));
        }
        return result;
    }

    /** 组装单条租赁记录，保持前端字段名不变。 */
    private JsonNode toJson(Map<String, Object> row, List<Map<String, Object>> prepayments,
                            List<Map<String, Object>> historyContracts,
                            boolean legacyPrepaymentUnavailable, boolean historyUnavailable) {
        ObjectNode item = jsons.fromMap(row);
        item.set("prepayments", childArray(prepayments));
        item.set("historyContracts", childArray(historyContracts));
        item.put("legacyPrepaymentUnavailable", legacyPrepaymentUnavailable);
        item.put("historyUnavailable", historyUnavailable);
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
