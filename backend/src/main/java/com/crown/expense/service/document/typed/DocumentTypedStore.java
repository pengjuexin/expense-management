/**
 * 单据 formData 与 typed 侧表之间的翻译层。
 *
 * 已知业务字段写入 feikong_document_business；明细、付款、附件写入独立表；
 * 未映射或同一单据内语义冲突的字段写入 feikong_document_attribute，
 * 保证旧表单字段仍可完整回显，同时运行期不依赖动态表单 JSON 列。
 */
package com.crown.expense.service.document.typed;



import java.util.stream.Collectors;
import com.crown.expense.common.Java8Compat;
import com.crown.expense.common.Jsons;
import com.crown.expense.dao.document.DocumentTypedMapper;
import com.crown.expense.service.config.ConfigService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

@Component
public class DocumentTypedStore {
    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE;
    private static final int ATTRIBUTE_MAX_LENGTH = 4000;

    private static final Set<String> HEADER_KEYS = Java8Compat.setOf("summary", "amount", "department", "businessTypeName");
    private static final Set<String> PAYMENT_HEADER_KEYS = Java8Compat.setOf("payeeName", "payeeUnit", "bankName", "bankAccount", "paymentAmount");
    private static final Set<String> ITEM_KEYS = Java8Compat.setOf("expenseItems", "invoiceItems");
    private static final Set<String> PAYMENT_KEYS = Java8Compat.setOf("paymentDetails", "paymentRows");
    private static final Set<String> PERIOD_KEYS = Java8Compat.setOf(
            "servicePeriod", "advertisingDates", "insurancePeriod", "labourDates", "trainingDates",
            "travelDates", "licensePeriod", "constructionPeriod", "settlementPeriod", "expensePeriod",
            "socialPeriod", "dormDates", "softwarePeriod");

    private final DocumentTypedMapper mapper;
    private final Jsons jsons;
    private final ConfigService configs;
    private final Map<String, FormShape> formShapeCache = new java.util.concurrent.ConcurrentHashMap<>();

    public DocumentTypedStore(DocumentTypedMapper mapper, Jsons jsons, ConfigService configs) {
        this.mapper = mapper;
        this.jsons = jsons;
        this.configs = configs;
    }

    /** 保存单据 formData 到 typed 侧表。 */
    @Transactional
    public void save(String type, String id, String organizationId, String formId, long formVersion, JsonNode formData,
                     boolean paymentDetailsEnabled) {
        if (formData == null || !formData.isObject()) return;
        FormShape shape = formShape(formId, formVersion);
        List<String> formKeys = shape.keys();
        if (formKeys.isEmpty()) formKeys = fieldNames(formData);
        Map<String, String> uniqueColumns = uniqueBusinessMappings(formKeys);

        Map<String, Object> business = new LinkedHashMap<>();
        List<Map<String, Object>> items = new ArrayList<>();
        List<Map<String, Object>> payments = new ArrayList<>();
        List<Map<String, Object>> attachments = new ArrayList<>();
        List<Map<String, Object>> attributes = new ArrayList<>();
        String itemCollectionKey = null;
        String paymentCollectionKey = null;
        int attributeOrder = 0;

        Iterator<Map.Entry<String, JsonNode>> fields = formData.fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            String key = entry.getKey();
            JsonNode value = entry.getValue();
            if (HEADER_KEYS.contains(key) || PAYMENT_HEADER_KEYS.contains(key)) continue;

            if (ITEM_KEYS.contains(key)) {
                itemCollectionKey = key;
                appendItems(items, type, id, organizationId, value);
                continue;
            }
            if (PAYMENT_KEYS.contains(key)) {
                if (!paymentDetailsEnabled) continue;
                paymentCollectionKey = key;
                appendPayments(payments, type, id, organizationId, value);
                continue;
            }
            if (isAttachment(value)) {
                appendAttachments(attachments, type, id, organizationId, key, value);
                continue;
            }

            String column = uniqueColumns.get(key);
            if (column != null && writeBusinessColumn(business, key, column, value)) continue;
            attributes.add(attribute(type, id, organizationId, key, value, attributeOrder++));
        }

        // 兼容只有 payeeUnit/payeeName/bankAccount 而没有 paymentDetails 的旧表单。
        if (paymentDetailsEnabled && payments.isEmpty()) {
            String payee = jsons.text(formData, "payeeUnit", jsons.text(formData, "payeeName", ""));
            if (!Java8Compat.isBlank(payee)) {
                payments.add(payment(type, id, organizationId, 0, formData));
                paymentCollectionKey = "paymentDetails";
            }
        }

        business.put("itemCollectionKey", itemCollectionKey);
        business.put("paymentCollectionKey", paymentCollectionKey);
        mapper.deleteBusiness(type, id);
        mapper.insertBusiness(type, id, organizationId, business);
        mapper.deleteItems(type, id);
        insertBatches(items, mapper::insertItems);
        mapper.deletePayments(type, id);
        insertBatches(payments, mapper::insertPayments);
        mapper.deleteAttachments(type, id);
        insertBatches(attachments, mapper::insertAttachments);
        mapper.deleteAttributes(type, id);
        insertBatches(attributes, mapper::insertAttributes);
    }

    /** 配置关闭关联付款后，清理草稿中的旧付款明细。 */
    @Transactional
    public void clearPaymentDetails(String type, String id) {
        mapper.deletePayments(type, id);
    }

    /** 批量组装单据时需要透传的单据头信息。 */
    public static final class DocumentInput {
        private final String id;
        private final String organizationId;
        private final String formId;
        private final long formVersion;
        private final String summary;
        private final BigDecimal amount;
        private final String department;
        private final String documentTypeName;

        public DocumentInput(String id, String organizationId, String formId, long formVersion,
                             String summary, BigDecimal amount, String department, String documentTypeName) {
            this.id = id;
            this.organizationId = organizationId;
            this.formId = formId;
            this.formVersion = formVersion;
            this.summary = summary;
            this.amount = amount;
            this.department = department;
            this.documentTypeName = documentTypeName;
        }

        public String id() { return id; }

        public String organizationId() { return organizationId; }

        public String formId() { return formId; }

        public long formVersion() { return formVersion; }

        public String summary() { return summary; }

        public BigDecimal amount() { return amount; }

        public String department() { return department; }

        public String documentTypeName() { return documentTypeName; }
    }

    /** 单据 typed 数据：前端原有 formData 与业务字段 DTO。 */
    public static final class AssembledDocument {
        private final ObjectNode formData;
        private final ObjectNode business;

        public AssembledDocument(ObjectNode formData, ObjectNode business) {
            this.formData = formData;
            this.business = business;
        }

        public ObjectNode formData() { return formData; }

        public ObjectNode business() { return business; }
    }

    /**
     * 批量从 typed 侧表组装单据数据，避免列表逐行查询。
     * includeDetails=false 时只读取业务字段和扩展属性（列表/选项场景），不加载明细、付款和附件。
     */
    public Map<String, AssembledDocument> assembleBatch(String type, List<DocumentInput> inputs, boolean includeDetails) {
        if (inputs == null || inputs.isEmpty()) return Java8Compat.mapOf();
        List<String> ids = inputs.stream().map(DocumentInput::id)
                .filter(id -> id != null && !Java8Compat.isBlank(id)).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) return Java8Compat.mapOf();

        Map<String, Map<String, Object>> businessById = new HashMap<>();
        for (Map<String, Object> row : safeList(mapper.selectBusinessBatch(type, ids))) {
            String id = documentIdOf(row);
            if (id != null) businessById.put(id, row);
        }
        Map<String, List<Map<String, Object>>> itemsById = new HashMap<>();
        Map<String, List<Map<String, Object>>> paymentsById = new HashMap<>();
        Map<String, List<Map<String, Object>>> attachmentsById = new HashMap<>();
        Map<String, List<Map<String, Object>>> attributesById = new HashMap<>();
        // 扩展属性承载项目名称等列表/关联展示字段，轻量模式也一并加载；明细/付款/附件仅在详情模式加载。
        groupByDocument(mapper.selectAttributesBatch(type, ids), attributesById);
        if (includeDetails) {
            groupByDocument(mapper.selectItemsBatch(type, ids), itemsById);
            groupByDocument(mapper.selectPaymentsBatch(type, ids), paymentsById);
            groupByDocument(mapper.selectAttachmentsBatch(type, ids), attachmentsById);
        }

        Map<String, AssembledDocument> result = new HashMap<>();
        for (DocumentInput input : inputs) {
            String id = input.id();
            if (id == null || result.containsKey(id)) continue;
            Map<String, Object> business = businessById.get(id);
            List<Map<String, Object>> items = itemsById.getOrDefault(id, Java8Compat.listOf());
            List<Map<String, Object>> payments = paymentsById.getOrDefault(id, Java8Compat.listOf());
            List<Map<String, Object>> attachments = attachmentsById.getOrDefault(id, Java8Compat.listOf());
            List<Map<String, Object>> attributes = attributesById.getOrDefault(id, Java8Compat.listOf());
            boolean hasTyped = business != null || !items.isEmpty() || !payments.isEmpty()
                    || !attachments.isEmpty() || !attributes.isEmpty();
            ObjectNode formData = hasTyped
                    ? buildFormData(input, business, items, payments, attachments, attributes) : null;
            ObjectNode businessDto = business == null || business.isEmpty() ? null : businessDto(business);
            if (formData == null && businessDto == null) continue;
            result.put(id, new AssembledDocument(formData, businessDto));
        }
        return result;
    }

    /** 从已加载的 typed 侧表数据组装前端原有 formData。 */
    private ObjectNode buildFormData(DocumentInput input, Map<String, Object> business,
                                     List<Map<String, Object>> items, List<Map<String, Object>> payments,
                                     List<Map<String, Object>> attachments, List<Map<String, Object>> attributes) {
        FormShape shape = formShape(input.formId(), input.formVersion());
        List<String> formKeys = shape.keys();
        Map<String, String> uniqueColumns = uniqueBusinessMappings(formKeys);
        Map<String, Map<String, Object>> attributesByKey = new LinkedHashMap<>();
        for (Map<String, Object> attribute : attributes) {
            attributesByKey.put(string(attribute.get("fieldKey")), attribute);
        }

        ObjectNode formData = jsons.mapper().createObjectNode();
        putIfPresent(formData, "summary", input.summary());
        if (input.amount() != null) formData.put("amount", input.amount());
        putIfPresent(formData, "department", input.department());
        putIfPresent(formData, "businessTypeName", input.documentTypeName());

        for (String key : formKeys) {
            if (HEADER_KEYS.contains(key) || PAYMENT_HEADER_KEYS.contains(key)) continue;
            if (ITEM_KEYS.contains(key) || PAYMENT_KEYS.contains(key)) continue;
            String column = uniqueColumns.get(key);
            if (column != null) {
                JsonNode value = readBusinessColumn(key, column, business);
                if (value != null && !value.isNull()) formData.set(key, value);
            } else if (attributesByKey.containsKey(key)) {
                formData.set(key, attributeValue(attributesByKey.get(key)));
            }
        }

        // 部门 ID 是系统属性，不是动态表单字段，详情组装时需要从属性表单独回填。
        if (attributesByKey.containsKey("departmentId")) {
            formData.set("departmentId", attributeValue(attributesByKey.get("departmentId")));
        }

        String itemKey = business == null ? null : string(value(business, "itemCollectionKey", "item_collection_key"));
        if (itemKey == null || Java8Compat.isBlank(itemKey)) itemKey = items.isEmpty() ? null : "expenseItems";
        if (itemKey != null && !items.isEmpty()) formData.set(itemKey, itemArray(items));

        String paymentKey = business == null ? null : string(value(business, "paymentCollectionKey", "payment_collection_key"));
        if (paymentKey == null || Java8Compat.isBlank(paymentKey)) paymentKey = payments.isEmpty() ? null : "paymentDetails";
        if (paymentKey != null && !payments.isEmpty()) {
            formData.set(paymentKey, paymentArray(payments));
            Map<String, Object> first = payments.get(0);
            putIfPresent(formData, "payeeName", first.get("payeeName"));
            putIfPresent(formData, "payeeUnit", first.get("payeeName"));
            putIfPresent(formData, "bankAccount", first.get("bankAccount"));
            Object paymentAmount = first.get("amount");
            if (paymentAmount != null) formData.put("paymentAmount", decimal(paymentAmount));
        }

        Map<String, List<Map<String, Object>>> attachmentsByField = new LinkedHashMap<>();
        for (Map<String, Object> attachment : attachments) {
            attachmentsByField.computeIfAbsent(string(attachment.get("fieldCode")), ignored -> new ArrayList<>()).add(attachment);
        }
        for (Map.Entry<String, List<Map<String, Object>>> entry : attachmentsByField.entrySet()) {
            List<Map<String, Object>> rows = entry.getValue();
            if (rows.size() == 1) formData.set(entry.getKey(), attachmentObject(rows.get(0)));
            else {
                ArrayNode array = formData.putArray(entry.getKey());
                for (Map<String, Object> row : rows) array.add(attachmentObject(row));
            }
        }

        // attributes 中可能还有表单配置缺失的旧字段，全部补回。
        for (Map.Entry<String, Map<String, Object>> entry : attributesByKey.entrySet()) {
            if (!formData.has(entry.getKey())) formData.set(entry.getKey(), attributeValue(entry.getValue()));
        }
        return formData;
    }

    /** 单据 typed 业务字段 DTO；供列表/详情直接使用，不再要求前端解析 formData。 */
    private ObjectNode businessDto(Map<String, Object> business) {
        ObjectNode result = jsons.mapper().createObjectNode();
        for (Map.Entry<String, Object> entry : business.entrySet()) {
            String key = camel(entry.getKey());
            if ("itemCollectionKey".equals(key) || "paymentCollectionKey".equals(key)) continue;
            if ("documentType".equals(key) || "documentId".equals(key) || "organizationId".equals(key)
                    || "createdAt".equals(key) || "updatedAt".equals(key)) continue;
            Object value = entry.getValue();
            if (value == null) continue;
            if (value instanceof BigDecimal) result.put(key, (BigDecimal) value);
            else if (value instanceof Integer) result.put(key, (Integer) value);
            else if (value instanceof Long) result.put(key, (Long) value);
            else if (value instanceof Number) result.put(key, ((Number) value).doubleValue());
            else if (value instanceof Boolean) result.put(key, (Boolean) value);
            else if (value instanceof java.sql.Date || value instanceof LocalDate) {
                String text = dateText(value);
                if (text != null) result.put(key, text);
            } else result.put(key, value.toString());
        }
        return result;
    }

    private List<Map<String, Object>> safeList(List<Map<String, Object>> rows) {
        return rows == null ? Java8Compat.listOf() : rows;
    }

    private void groupByDocument(List<Map<String, Object>> rows, Map<String, List<Map<String, Object>>> target) {
        for (Map<String, Object> row : safeList(rows)) {
            String id = documentIdOf(row);
            if (id != null) target.computeIfAbsent(id, ignored -> new ArrayList<>()).add(row);
        }
    }

    private String documentIdOf(Map<String, Object> row) {
        Object id = row.get("documentId");
        if (id == null) id = row.get("document_id");
        return id == null ? null : id.toString();
    }

    private String camel(String snake) {
        StringBuilder result = new StringBuilder(snake.length());
        boolean upper = false;
        for (char ch : snake.toCharArray()) {
            if (ch == '_') { upper = true; continue; }
            result.append(upper ? Character.toUpperCase(ch) : ch);
            upper = false;
        }
        return result.toString();
    }

    /** 删除单据 typed 数据。 */
    @Transactional
    public void delete(String type, String id) {
        mapper.deleteBusiness(type, id);
        mapper.deleteItems(type, id);
        mapper.deletePayments(type, id);
        mapper.deleteAttachments(type, id);
        mapper.deleteAttributes(type, id);
    }

    private void insertBatches(List<Map<String, Object>> rows, Consumer<List<Map<String, Object>>> insert) {
        for (int start = 0; start < rows.size(); start += 250) {
            insert.accept(rows.subList(start, Math.min(start + 250, rows.size())));
        }
    }

    private Map<String, String> uniqueBusinessMappings(List<String> formKeys) {
        Map<String, Integer> fallbackCounts = new HashMap<>();
        for (String key : formKeys) {
            String column = BusinessFieldAliases.canonical(key);
            if (column != null) fallbackCounts.merge(column, 1, Integer::sum);
        }
        Map<String, String> result = new HashMap<>();
        for (String key : formKeys) {
            String column = BusinessFieldAliases.canonical(key);
            if (column != null && fallbackCounts.getOrDefault(column, 0) == 1) {
                result.put(key, column);
            }
        }
        return result;
    }

    private FormShape formShape(String formId, long formVersion) {
        if (formId == null || Java8Compat.isBlank(formId)) return FormShape.EMPTY;
        String cacheKey = formId + "#" + formVersion;
        FormShape cached = formShapeCache.get(cacheKey);
        if (cached != null) return cached;
        JsonNode form;
        try {
            form = configs.form(formId, formVersion <= 0 ? null : formVersion);
        } catch (RuntimeException exception) {
            return FormShape.EMPTY;
        }
        if (form == null) return FormShape.EMPTY;
        List<String> keys = new ArrayList<>();
        collectFields(form.path("schema").path("fields"), keys);
        JsonNode groups = form.path("groups");
        if (groups.isArray()) for (JsonNode group : groups) collectFields(group.path("fields"), keys);
        FormShape shape = new FormShape(keys);
        if (!keys.isEmpty()) formShapeCache.put(cacheKey, shape);
        return shape;
    }

    private void collectFields(JsonNode fields, List<String> keys) {
        if (!fields.isArray()) return;
        for (JsonNode field : fields) {
            String key = field.path("key").asText("");
            if (Java8Compat.isBlank(key) || keys.contains(key)) continue;
            keys.add(key);
        }
    }

    private static final class FormShape {
        private static final FormShape EMPTY = new FormShape(Java8Compat.<String>listOf());
        private final List<String> keys;

        private FormShape(List<String> keys) {
            this.keys = keys;
        }

        private List<String> keys() { return keys; }
    }

    private List<String> fieldNames(JsonNode formData) {
        List<String> result = new ArrayList<>();
        Iterator<String> fields = formData.fieldNames();
        while (fields.hasNext()) result.add(fields.next());
        return result;
    }

    private boolean writeBusinessColumn(Map<String, Object> business, String key, String column, JsonNode value) {
        if (value == null || value.isNull()) return true;
        String raw = value.asText("");
        switch (column) {
            case "businessStartDate": {
                if (PERIOD_KEYS.contains(key)) {
                    business.put("periodText", raw);
                    String[] range = splitPeriod(raw);
                    if (range[0] != null) business.put("businessStartDate", range[0]);
                    if (range[1] != null) business.put("businessEndDate", range[1]);
                } else {
                    String date = normalizeDate(raw);
                    if (date == null) return false;
                    business.put("businessStartDate", date);
                }
                return true;
            }
            case "businessEndDate": {
                String date = normalizeDate(raw);
                if (date == null) return false;
                business.put("businessEndDate", date);
                return true;
            }
            case "expenseStartDate":
            case "expenseEndDate":
            case "expectedReturnDate":
            case "expectedPaymentDate":
            case "receiptDate": {
                String date = normalizeDate(raw);
                if (date == null) return false;
                business.put(column, date);
                return true;
            }
            case "taxRate": {
                business.put("taxRateText", raw);
                BigDecimal rate = percentage(raw);
                if (rate == null) return false;
                business.put("taxRate", rate);
                return true;
            }
            case "quantity":
            case "areaSqm":
            case "unitPrice":
            case "estimatedTaxInclusiveAmount":
            case "offsetAmount":
            case "rechargeAmount":
            case "retentionAmount":
            case "monthlyRent":
            case "monthlyPropertyFee":
            case "depositAmount":
            case "prepaymentAmount": {
                BigDecimal number = numeric(raw);
                if (number == null) return false;
                business.put(column, number);
                return true;
            }
            case "invoiceCount":
            case "headcount": {
                BigDecimal number = numeric(raw);
                if (number == null) return false;
                business.put(column, number.intValue());
                return true;
            }
            case "invoiceRequired": {
                business.put(column, booleanValue(raw));
                return true;
            }
            default: {
                business.put(column, raw);
                return true;
            }
        }
    }

    private JsonNode readBusinessColumn(String key, String column, Map<String, Object> business) {
        if (business == null) return null;
        if ("businessStartDate".equals(column) && PERIOD_KEYS.contains(key)) {
            Object period = value(business, "periodText", "period_text");
            if (period != null && !Java8Compat.isBlank(period.toString())) return jsons.mapper().getNodeFactory().textNode(period.toString());
            String start = dateText(value(business, "businessStartDate", "business_start_date"));
            String end = dateText(value(business, "businessEndDate", "business_end_date"));
            if (start == null && end == null) return null;
            return jsons.mapper().getNodeFactory().textNode((start == null ? "" : start) + " ~ " + (end == null ? "" : end));
        }
        Object raw = value(business, column, snake(column));
        if (raw == null) return null;
        if ("taxRate".equals(column)) {
            Object text = value(business, "taxRateText", "tax_rate_text");
            return jsons.mapper().getNodeFactory().textNode(text == null ? formatPercent(raw) : text.toString());
        }
        if ("invoiceRequired".equals(column)) {
            boolean flag;
            if (raw instanceof Boolean) flag = (Boolean) raw;
            else if (raw instanceof Number) flag = ((Number) raw).intValue() != 0;
            else flag = booleanValue(raw.toString());
            return jsons.mapper().getNodeFactory().booleanNode(flag);
        }
        if ("estimatedTaxInclusiveAmount".equals(column) || "quantity".equals(column)
                || "areaSqm".equals(column) || "unitPrice".equals(column) || "offsetAmount".equals(column)
                || "rechargeAmount".equals(column) || "retentionAmount".equals(column)
                || "monthlyRent".equals(column) || "monthlyPropertyFee".equals(column)
                || "depositAmount".equals(column) || "prepaymentAmount".equals(column)) {
            BigDecimal decimal = decimal(raw);
            return decimal == null ? null : numberNode(decimal);
        }
        if (raw instanceof java.sql.Date || raw instanceof LocalDate || raw instanceof java.util.Date) {
            String text = dateText(raw);
            return text == null ? null : jsons.mapper().getNodeFactory().textNode(text);
        }
        return jsons.mapper().getNodeFactory().textNode(raw.toString());
    }

    /** DECIMAL(18,4) 读回后去掉无意义的尾随零，避免提交校验误判为超过两位小数。 */
    private JsonNode numberNode(BigDecimal value) {
        BigDecimal normalized = value.stripTrailingZeros();
        if (normalized.scale() < 0) normalized = normalized.setScale(0);
        return jsons.mapper().getNodeFactory().numberNode(normalized);
    }

    private void appendItems(List<Map<String, Object>> items, String type, String id, String organizationId, JsonNode rows) {
        if (rows == null || !rows.isArray()) return;
        int index = items.size();
        for (JsonNode row : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("itemId", UUID.randomUUID().toString());
            item.put("organizationId", organizationId);
            item.put("documentType", type);
            item.put("documentId", id);
            item.put("itemKind", "EXPENSE");
            item.put("lineNo", index);
            item.put("sortOrder", index);
            item.put("feeType", nullable(text(row, "feeType")));
            item.put("itemName", nullable(text(row, "itemName")));
            item.put("projectName", nullable(text(row, "projectName")));
            item.put("supplierName", nullable(text(row, "supplierName")));
            String occurredAt = text(row, "occurredAt");
            if (!Java8Compat.isBlank(occurredAt)) {
                item.put("occurredPeriodText", occurredAt);
                String[] range = splitPeriod(occurredAt);
                item.put("occurredStartDate", range[0]);
                item.put("occurredEndDate", range[1]);
            }
            item.put("invoiceNo", nullable(text(row, "invoiceNo")));
            item.put("invoiceCode", nullable(text(row, "invoiceCode")));
            item.put("invoiceType", nullable(text(row, "invoiceType")));
            String invoiceDate = normalizeDate(text(row, "invoiceDate"));
            item.put("invoiceDate", invoiceDate);
            item.put("checkCode", nullable(text(row, "checkCode")));
            String taxRateText = text(row, "taxRate");
            item.put("taxRateText", nullable(taxRateText));
            BigDecimal taxRate = percentage(taxRateText);
            item.put("taxRate", taxRate);
            item.put("amount", numericOrZero(text(row, "amount")));
            item.put("taxAmount", numericOrZero(text(row, "taxAmount")));
            item.put("netAmount", numericOrZero(text(row, "netAmount")));
            item.put("quantity", numeric(text(row, "quantity")));
            item.put("unit", nullable(text(row, "unit")));
            item.put("unitPrice", numeric(text(row, "unitPrice")));
            item.put("ocrStatus", nullable(text(row, "ocrStatus")));
            item.put("invoiceFileName", nullable(text(row, "invoiceFileName")));
            item.put("attachmentId", nullable(text(row, "attachmentId")));
            item.put("verifyStatus", nullable(text(row, "verifyStatus")));
            item.put("verifyMessage", nullable(text(row, "verifyMessage")));
            items.add(item);
            index++;
        }
    }

    private void appendPayments(List<Map<String, Object>> payments, String type, String id, String organizationId, JsonNode rows) {
        if (rows == null || !rows.isArray()) return;
        int index = payments.size();
        for (JsonNode row : rows) {
            payments.add(payment(type, id, organizationId, index++, row));
        }
    }

    private Map<String, Object> payment(String type, String id, String organizationId, int lineNo, JsonNode row) {
        Map<String, Object> payment = new LinkedHashMap<>();
        payment.put("paymentId", UUID.randomUUID().toString());
        payment.put("organizationId", organizationId);
        payment.put("documentType", type);
        payment.put("documentId", id);
        payment.put("lineNo", lineNo);
        String payee = text(row, "payeeUnit");
        if (Java8Compat.isBlank(payee)) payee = text(row, "payeeName");
        payment.put("payeeName", payee);
        payment.put("bankName", nullable(text(row, "bankName")));
        payment.put("bankAccount", nullable(text(row, "bankAccount")));
        String amount = text(row, "amount");
        if (Java8Compat.isBlank(amount)) amount = text(row, "paymentAmount");
        payment.put("amount", numericOrZero(amount));
        String invoiceRequired = text(row, "invoiceRequired");
        payment.put("invoiceRequired", !Java8Compat.isBlank(invoiceRequired) && booleanValue(invoiceRequired));
        payment.put("invoiceCount", integer(text(row, "invoiceCount")));
        payment.put("memo", nullable(text(row, "memo")));
        return payment;
    }

    private boolean isAttachment(JsonNode value) {
        if (value == null || value.isNull()) return false;
        if (value.isObject() && !Java8Compat.isBlank(text(value, "attachmentId"))) return true;
        if (value.isArray()) {
            for (JsonNode row : value) if (!row.isObject() || Java8Compat.isBlank(text(row, "attachmentId"))) return false;
            return !value.isEmpty();
        }
        return false;
    }

    private void appendAttachments(List<Map<String, Object>> attachments, String type, String id,
                                   String organizationId, String fieldKey, JsonNode value) {
        if (value.isObject()) {
            attachments.add(attachment(type, id, organizationId, fieldKey, value, 0));
            return;
        }
        int index = 0;
        for (JsonNode row : value) attachments.add(attachment(type, id, organizationId, fieldKey, row, index++));
    }

    private Map<String, Object> attachment(String type, String id, String organizationId,
                                           String fieldKey, JsonNode row, int order) {
        Map<String, Object> attachment = new LinkedHashMap<>();
        attachment.put("organizationId", organizationId);
        attachment.put("documentType", type);
        attachment.put("documentId", id);
        attachment.put("fieldCode", fieldKey);
        attachment.put("attachmentId", text(row, "attachmentId"));
        String name = text(row, "name");
        if (Java8Compat.isBlank(name)) name = text(row, "fileName");
        attachment.put("originalName", nullable(name));
        attachment.put("sortOrder", order);
        return attachment;
    }

    private Map<String, Object> attribute(String type, String id, String organizationId,
                                          String key, JsonNode value, int order) {
        Map<String, Object> attribute = new LinkedHashMap<>();
        attribute.put("organizationId", organizationId);
        attribute.put("documentType", type);
        attribute.put("documentId", id);
        attribute.put("fieldKey", key);
        attribute.put("sortOrder", order);
        if (value.isNumber()) {
            attribute.put("valueType", "NUMBER");
            attribute.put("valueText", value.asText());
        } else if (value.isBoolean()) {
            attribute.put("valueType", "BOOLEAN");
            attribute.put("valueText", value.asText());
        } else if (value.isObject() || value.isArray()) {
            attribute.put("valueType", "JSON");
            attribute.put("valueText", truncate(jsons.write(value)));
        } else {
            attribute.put("valueType", "TEXT");
            attribute.put("valueText", truncate(value.asText("")));
        }
        return attribute;
    }

    private JsonNode attributeValue(Map<String, Object> attribute) {
        String type = string(attribute.get("valueType"));
        String text = string(attribute.get("valueText"));
        if (text == null) return jsons.mapper().getNodeFactory().nullNode();
        String valueType = type == null ? "TEXT" : type.toUpperCase();
        switch (valueType) {
            case "NUMBER": {
                BigDecimal decimal = numeric(text);
                return decimal == null ? jsons.mapper().getNodeFactory().nullNode()
                        : jsons.mapper().getNodeFactory().numberNode(decimal);
            }
            case "BOOLEAN":
                return jsons.mapper().getNodeFactory().booleanNode(Boolean.parseBoolean(text));
            case "JSON":
                return jsons.parse(text);
            default:
                return jsons.mapper().getNodeFactory().textNode(text);
        }
    }

    private ArrayNode itemArray(List<Map<String, Object>> items) {
        ArrayNode array = jsons.mapper().createArrayNode();
        for (Map<String, Object> item : items) {
            ObjectNode row = array.addObject();
            putIfPresent(row, "feeType", item.get("feeType"));
            putIfPresent(row, "invoiceType", item.get("invoiceType"));
            putIfPresent(row, "invoiceCode", item.get("invoiceCode"));
            putIfPresent(row, "invoiceNo", item.get("invoiceNo"));
            Object taxRateText = item.get("taxRateText");
            if (taxRateText != null) row.put("taxRate", taxRateText.toString());
            else {
                Object taxRate = item.get("taxRate");
                if (taxRate != null) row.put("taxRate", formatPercent(taxRate));
            }
            putIfPresent(row, "invoiceDate", item.get("invoiceDate"));
            putIfPresent(row, "amount", item.get("amount"));
            putIfPresent(row, "taxAmount", item.get("taxAmount"));
            putIfPresent(row, "netAmount", item.get("netAmount"));
            putIfPresent(row, "checkCode", item.get("checkCode"));
            putIfPresent(row, "quantity", item.get("quantity"));
            putIfPresent(row, "unit", item.get("unit"));
            putIfPresent(row, "unitPrice", item.get("unitPrice"));
            putIfPresent(row, "projectName", item.get("projectName"));
            putIfPresent(row, "supplierName", item.get("supplierName"));
            putIfPresent(row, "ocrStatus", item.get("ocrStatus"));
            putIfPresent(row, "invoiceFileName", item.get("invoiceFileName"));
            putIfPresent(row, "attachmentId", item.get("attachmentId"));
            putIfPresent(row, "verifyStatus", item.get("verifyStatus"));
            putIfPresent(row, "verifyMessage", item.get("verifyMessage"));
            Object occurredPeriod = item.get("occurredPeriodText");
            if (occurredPeriod != null) row.put("occurredAt", occurredPeriod.toString());
            else {
                String start = dateText(item.get("occurredStartDate"));
                String end = dateText(item.get("occurredEndDate"));
                if (start != null || end != null) row.put("occurredAt", (start == null ? "" : start) + " ~ " + (end == null ? "" : end));
            }
        }
        return array;
    }

    private ArrayNode paymentArray(List<Map<String, Object>> payments) {
        ArrayNode array = jsons.mapper().createArrayNode();
        for (Map<String, Object> payment : payments) {
            ObjectNode row = array.addObject();
            putIfPresent(row, "payeeUnit", payment.get("payeeName"));
            putIfPresent(row, "payeeName", payment.get("payeeName"));
            putIfPresent(row, "bankName", payment.get("bankName"));
            putIfPresent(row, "bankAccount", payment.get("bankAccount"));
            putIfPresent(row, "amount", payment.get("amount"));
            Object invoiceRequired = payment.get("invoiceRequired");
            if (invoiceRequired != null && (Boolean.TRUE.equals(invoiceRequired) || "1".equals(invoiceRequired.toString()))) {
                row.put("invoiceRequired", true);
            }
            putIfPresent(row, "invoiceCount", payment.get("invoiceCount"));
            putIfPresent(row, "memo", payment.get("memo"));
        }
        return array;
    }

    private ObjectNode attachmentObject(Map<String, Object> attachment) {
        ObjectNode node = jsons.mapper().createObjectNode();
        String id = string(attachment.get("attachmentId"));
        node.put("attachmentId", id);
        node.put("id", id);
        putIfPresent(node, "name", attachment.get("originalName"));
        if (!Java8Compat.isBlank(id)) node.put("url", "/api/attachments/" + id);
        return node;
    }

    private void putIfPresent(ObjectNode node, String field, Object value) {
        if (value == null) return;
        if (value instanceof BigDecimal) node.put(field, (BigDecimal) value);
        else if (value instanceof Number) node.put(field, decimal(value));
        else if (value instanceof Boolean) node.put(field, (Boolean) value);
        else if (value instanceof java.sql.Date || value instanceof LocalDate || value instanceof java.util.Date) {
            String text = dateText(value);
            if (text != null) node.put(field, text);
        } else if (!Java8Compat.isBlank(value.toString())) node.put(field, value.toString());
    }

    private Object value(Map<String, Object> map, String camel, String snake) {
        if (map == null) return null;
        Object found = map.get(camel);
        if (found != null || map.containsKey(camel)) return found;
        return map.get(snake);
    }

    private String string(Object value) {
        return value == null ? null : value.toString();
    }

    private String snake(String camel) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < camel.length(); i++) {
            char ch = camel.charAt(i);
            if (Character.isUpperCase(ch)) result.append('_').append(Character.toLowerCase(ch));
            else result.append(ch);
        }
        return result.toString();
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node == null ? null : node.get(field);
        return value == null || value.isNull() ? "" : value.asText("");
    }

    private String nullable(String value) {
        return value == null || Java8Compat.isBlank(value) ? null : value;
    }

    private String truncate(String value) {
        if (value == null) return null;
        return value.length() <= ATTRIBUTE_MAX_LENGTH ? value : value.substring(0, ATTRIBUTE_MAX_LENGTH);
    }

    private String normalizeDate(String value) {
        if (value == null || Java8Compat.isBlank(value)) return null;
        String text = value.trim();
        try {
            return LocalDate.parse(text, ISO_DATE).toString();
        } catch (DateTimeParseException ignored) { }
        try {
            if (text.matches("\\d{8}")) return LocalDate.parse(text.substring(0, 4) + "-" + text.substring(4, 6) + "-" + text.substring(6, 8)).toString();
            if (text.matches("\\d{4}/\\d{2}/\\d{2}")) return LocalDate.parse(text.replace('/', '-')).toString();
        } catch (DateTimeParseException ignored) { }
        return null;
    }

    private String dateText(Object value) {
        if (value == null) return null;
        if (value instanceof java.sql.Date) return ((java.sql.Date) value).toLocalDate().toString();
        if (value instanceof LocalDate) return ((LocalDate) value).toString();
        if (value instanceof java.sql.Timestamp) return ((java.sql.Timestamp) value).toLocalDateTime().toLocalDate().toString();
        if (value instanceof java.util.Date) return ((java.util.Date) value).toInstant().atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString();
        String text = value.toString();
        return text.length() >= 10 ? text.substring(0, 10) : text;
    }

    private String[] splitPeriod(String value) {
        if (value == null) return new String[]{null, null};
        for (String separator : Java8Compat.listOf(" ~ ", "~", " 至 ", "至", " - ", "—")) {
            int index = value.indexOf(separator);
            if (index > 0) {
                String start = normalizeDate(value.substring(0, index).trim());
                String end = normalizeDate(value.substring(index + separator.length()).trim());
                if (start != null || end != null) return new String[]{start, end};
            }
        }
        return new String[]{null, null};
    }

    private BigDecimal numeric(String value) {
        if (value == null || Java8Compat.isBlank(value)) return null;
        try {
            return new BigDecimal(value.replace(",", "").replace("%", "").trim());
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private BigDecimal numericOrZero(String value) {
        BigDecimal number = numeric(value);
        return number == null ? BigDecimal.ZERO : number;
    }

    private Integer integer(String value) {
        BigDecimal number = numeric(value);
        return number == null ? null : number.intValue();
    }

    private BigDecimal decimal(Object value) {
        if (value == null) return null;
        if (value instanceof BigDecimal) return (BigDecimal) value;
        if (value instanceof Number) return new BigDecimal(value.toString());
        return numeric(value.toString());
    }

    private BigDecimal percentage(String value) {
        BigDecimal number = numeric(value);
        if (number == null) return null;
        return value != null && value.contains("%") ? number.movePointLeft(2) : number;
    }

    private String formatPercent(Object value) {
        BigDecimal number = decimal(value);
        if (number == null) return null;
        return number.multiply(new BigDecimal("100")).stripTrailingZeros().toPlainString() + "%";
    }

    private boolean booleanValue(String value) {
        if (value == null) return false;
        String text = value.trim();
        return "是".equals(text) || "有".equals(text) || "true".equalsIgnoreCase(text) || "1".equals(text);
    }
}
