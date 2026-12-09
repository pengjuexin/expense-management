/**
 * 业务字段字典服务。
 *
 * 字典表 feikong_business_field 是表单字段与 typed 业务列之间的权威映射：
 * - 配置中心发布表单时校验 businessField 是否存在、是否重复；
 * - 单据翻译层按 businessField 找到 feikong_document_business 目标列。
 * 字典尚未初始化时退回内置别名集合，保证旧库仍可启动。
 */
package com.crown.expense.service.config;

import com.crown.expense.common.ApiException;
import com.crown.expense.dao.config.BusinessFieldMapper;
import com.crown.expense.service.document.typed.BusinessFieldAliases;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class BusinessFieldService {
    private static final Logger log = LoggerFactory.getLogger(BusinessFieldService.class);
    private static final Set<String> NON_SCALAR_COMPONENTS = Set.of("table", "file", "upload", "attachment");

    private final BusinessFieldMapper mapper;
    private volatile Map<String, BusinessField> cache;

    public BusinessFieldService(BusinessFieldMapper mapper) {
        this.mapper = mapper;
    }

    /** 单个字典项；不存在或停用时返回 null。 */
    public BusinessField field(String businessFieldKey) {
        if (businessFieldKey == null || businessFieldKey.isBlank()) return null;
        BusinessField field = fields().get(businessFieldKey);
        return field != null && field.enabled() ? field : null;
    }

    /** 字典项对应的 typed 业务列（驼峰，如 projectCode）；非单据头表字段返回 null。 */
    public String column(String businessFieldKey) {
        BusinessField field = field(businessFieldKey);
        if (field == null || !"feikong_document_business".equals(field.targetTable())) return null;
        return field.targetColumn();
    }

    /** 字典项是否存在且启用。 */
    public boolean existsEnabled(String businessFieldKey) {
        return field(businessFieldKey) != null;
    }

    /** 前端配置中心使用的字典列表。 */
    public List<Map<String, Object>> list() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (BusinessField field : fields().values()) {
            if (!field.enabled()) continue;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("businessFieldKey", field.key());
            row.put("fieldLabel", field.label());
            row.put("targetTable", field.targetTable());
            row.put("targetColumn", field.targetColumn());
            row.put("valueType", field.valueType());
            row.put("collectionScope", field.scope());
            row.put("sortOrder", field.sortOrder());
            row.put("enabled", field.enabled());
            result.add(row);
        }
        return result;
    }

    /** 字典变更后清除缓存。 */
    public void reload() {
        cache = null;
    }

    /**
     * 发布表单前校验业务字段映射。
     * 未配置 businessField 的字段允许存在，运行期会落到 attribute 兜底。
     */
    public void validateForm(String formKey, JsonNode form) {
        Map<String, BusinessField> dictionary = fields();
        List<String> errors = new ArrayList<>();
        Set<String> fieldKeys = new LinkedHashSet<>();
        Map<String, String> targetOwners = new HashMap<>();
        collectFields(form.path("groups"), dictionary, fieldKeys, targetOwners, errors);
        collectFields(form.path("schema").path("fields"), dictionary, fieldKeys, targetOwners, errors);
        if (!errors.isEmpty()) {
            throw ApiException.badRequest("表单[" + formKey + "]业务字段映射校验失败：" + String.join("；", errors));
        }
    }

    private void collectFields(JsonNode fields, Map<String, BusinessField> dictionary, Set<String> fieldKeys,
                               Map<String, String> targetOwners, List<String> errors) {
        if (fields == null || !fields.isArray()) return;
        for (JsonNode field : fields) {
            String fieldKey = field.path("key").asText("");
            if (fieldKey.isBlank() || !fieldKeys.add(fieldKey)) continue;
            String businessFieldKey = businessFieldKey(field);
            if (businessFieldKey == null) continue;

            String componentType = field.path("type").asText("");
            if (NON_SCALAR_COMPONENTS.contains(componentType)) {
                errors.add("字段[" + fieldKey + "]是" + componentType + "类型，不能直接映射业务字段");
                continue;
            }
            BusinessField businessField = dictionary.get(businessFieldKey);
            if (businessField == null || !businessField.enabled()) {
                errors.add("字段[" + fieldKey + "]映射的业务字段不存在或已停用：" + businessFieldKey);
                continue;
            }
            if (!"feikong_document_business".equals(businessField.targetTable())) {
                errors.add("字段[" + fieldKey + "]映射的业务字段暂不支持目标表["
                        + businessField.targetTable() + "]");
                continue;
            }
            String previous = targetOwners.putIfAbsent(businessFieldKey, fieldKey);
            if (previous != null) {
                errors.add("字段[" + previous + "]与[" + fieldKey + "]重复映射业务字段["
                        + businessField.label() + "]");
            }
        }
    }

    private String businessFieldKey(JsonNode field) {
        JsonNode value = field.path("businessField");
        String key = value.isObject() ? value.path("key").asText("") : value.asText("");
        key = key == null ? "" : key.trim();
        return key.isBlank() ? null : key;
    }

    private Map<String, BusinessField> fields() {
        Map<String, BusinessField> current = cache;
        if (current != null) return current;
        synchronized (this) {
            if (cache != null) return cache;
            cache = load();
            return cache;
        }
    }

    private Map<String, BusinessField> load() {
        Map<String, BusinessField> result = new LinkedHashMap<>();
        List<Map<String, Object>> rows;
        try {
            rows = mapper.selectBusinessFields();
        } catch (RuntimeException exception) {
            log.warn("业务字段字典读取失败，使用内置别名集合：{}", exception.getMessage());
            rows = List.of();
        }
        for (Map<String, Object> row : rows) {
            String key = string(row.get("businessFieldKey"));
            if (key == null || key.isBlank()) continue;
            String targetColumn = camel(string(row.get("targetColumn")));
            if (targetColumn == null || targetColumn.isBlank()) targetColumn = key;
            result.put(key, new BusinessField(
                    key,
                    defaultLabel(row.get("fieldLabel"), key),
                    defaultLabel(row.get("targetTable"), "feikong_document_business"),
                    targetColumn,
                    defaultLabel(row.get("valueType"), "TEXT"),
                    defaultLabel(row.get("collectionScope"), "HEADER"),
                    integer(row.get("sortOrder")),
                    bool(row.get("enabled"))));
        }
        if (result.isEmpty()) {
            log.warn("业务字段字典为空，使用内置别名集合；请执行 insert-all-data.sql 初始化 feikong_business_field");
            Set<String> keys = new LinkedHashSet<>(BusinessFieldAliases.all().values());
            int order = 0;
            for (String key : keys) {
                result.put(key, new BusinessField(key, key, "feikong_document_business",
                        key, "TEXT", "HEADER", order++, true));
            }
        }
        return result;
    }

    private static String defaultLabel(Object value, String fallback) {
        String text = string(value);
        return text == null || text.isBlank() ? fallback : text;
    }

    private static String string(Object value) {
        return value == null ? null : value.toString();
    }

    private static int integer(Object value) {
        if (value instanceof Number number) return number.intValue();
        try {
            return value == null ? 0 : Integer.parseInt(value.toString());
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static boolean bool(Object value) {
        if (value instanceof Boolean flag) return flag;
        if (value instanceof Number number) return number.intValue() != 0;
        return value != null && Boolean.parseBoolean(value.toString());
    }

    private static String camel(String text) {
        if (text == null || text.isBlank()) return null;
        StringBuilder result = new StringBuilder(text.length());
        boolean upper = false;
        for (char ch : text.toCharArray()) {
            if (ch == '_') {
                upper = true;
                continue;
            }
            result.append(upper ? Character.toUpperCase(ch) : ch);
            upper = false;
        }
        return result.toString();
    }

    /** 业务字段字典项。targetColumn 使用驼峰形式，与 DocumentTypedStore 的内部列名一致。 */
    public record BusinessField(String key, String label, String targetTable, String targetColumn,
                                String valueType, String scope, int sortOrder, boolean enabled) {
    }
}
