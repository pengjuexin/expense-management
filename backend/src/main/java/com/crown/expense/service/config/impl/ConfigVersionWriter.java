/**
 * 把设计器 JSON 写入关系化配置表。
 *
 * 表单设计器和迁移程序共用这里的解析逻辑，保证保存和迁移使用同一口径。
 */
package com.crown.expense.service.config.impl;

import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.dao.config.ConfigMapper;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class ConfigVersionWriter {
    private final ConfigMapper mapper;
    private final Jsons jsons;

    public ConfigVersionWriter(ConfigMapper mapper, Jsons jsons) {
        this.mapper = mapper;
        this.jsons = jsons;
    }

    /** 写入一份表单版本的分组、字段、选项、列和规则。 */
    public void writeForm(Long versionId, JsonNode form) {
        JsonNode groups = form.path("groups");
        Set<String> seenKeys = new HashSet<>();
        int groupCount = groups.isArray() ? groups.size() : 0;

        for (int groupIndex = 0; groupIndex < groupCount; groupIndex++) {
            JsonNode group = groups.get(groupIndex);
            Map<String, Object> groupRow = new LinkedHashMap<>();
            groupRow.put("formVersionId", versionId);
            groupRow.put("groupKey", jsons.text(group, "id", "group-" + groupIndex));
            groupRow.put("groupName", jsons.text(group, "name", "分组" + (groupIndex + 1)));
            groupRow.put("sortOrder", groupIndex);
            mapper.insertFormGroup(groupRow);
            Number groupId = (Number) groupRow.get("formGroupId");

            JsonNode fields = group.path("fields");
            for (int fieldIndex = 0; fields.isArray() && fieldIndex < fields.size(); fieldIndex++) {
                JsonNode field = fields.get(fieldIndex);
                String key = jsons.text(field, "key", "field_" + groupIndex + "_" + fieldIndex);
                if (!seenKeys.add(key)) continue;
                writeField(versionId, groupId == null ? null : groupId.longValue(), field, key, fieldIndex);
            }
        }

        // schema.fields 中未出现在分组里的字段保持为未分组字段。
        JsonNode schemaFields = form.path("schema").path("fields");
        int ungroupedIndex = 0;
        for (int i = 0; schemaFields.isArray() && i < schemaFields.size(); i++) {
            JsonNode field = schemaFields.get(i);
            String key = jsons.text(field, "key", "field_" + i);
            if (!seenKeys.add(key)) continue;
            writeField(versionId, null, field, key, ungroupedIndex++);
        }

        Map<String, Object> setting = new LinkedHashMap<>();
        setting.put("formVersionId", versionId);
        setting.put("amountMin", decimalOrNull(form.path("rules").path("amountMin")));
        setting.put("amountMax", decimalOrNull(form.path("rules").path("amountMax")));
        setting.put("amountAllowNegative", form.path("rules").path("amountAllowNegative").asBoolean(false) ? 1 : 0);
        mapper.insertFormSetting(setting);
    }

    private void writeField(Long versionId, Long groupId, JsonNode field, String key, int sortOrder) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("formVersionId", versionId);
        row.put("formGroupId", groupId);
        row.put("fieldKey", key);
        row.put("fieldLabel", jsons.text(field, "label", key));
        row.put("componentType", jsons.text(field, "type", "text"));
        row.put("valueType", jsons.text(field, "valueType", null));
        row.put("isRequired", field.path("required").asBoolean(false) ? 1 : 0);
        row.put("gridWidth", (int) jsons.number(field, "width", 12));
        row.put("placeholder", jsons.text(field, "placeholder", null));
        row.put("dataSource", jsons.text(field, "dataSource", null));
        row.put("dictionaryKey", jsons.text(field, "dictionary", null));
        row.put("businessFieldKey", businessFieldKey(field));
        row.put("showWhenLinked", field.path("showWhenLinked").asBoolean(false) ? 1 : 0);
        row.put("sortOrder", sortOrder);
        row.put("maxLength", field.hasNonNull("maxLength") ? field.path("maxLength").asInt() : null);
        row.put("minValue", decimalOrNull(field.path("minValue")));
        row.put("maxValue", decimalOrNull(field.path("maxValue")));
        row.put("defaultValue", jsons.text(field, "defaultValue", null));
        mapper.insertFormField(row);
        Number fieldId = (Number) row.get("formFieldId");
        if (fieldId == null) return;

        JsonNode options = field.path("options");
        for (int i = 0; options.isArray() && i < options.size(); i++) {
            JsonNode option = options.get(i);
            Map<String, Object> optionRow = new LinkedHashMap<>();
            optionRow.put("formFieldId", fieldId.longValue());
            optionRow.put("optionValue", jsons.text(option.isObject() ? option : null, "value",
                    option.isObject() ? jsons.text(option, "label", option.toString()) : option.asText()));
            optionRow.put("optionLabel", option.isObject() ? jsons.text(option, "label", option.path("value").asText()) : option.asText());
            optionRow.put("sortOrder", i);
            mapper.insertFormFieldOption(optionRow);
        }

        JsonNode columns = field.path("columns");
        for (int i = 0; columns.isArray() && i < columns.size(); i++) {
            JsonNode column = columns.get(i);
            Map<String, Object> columnRow = new LinkedHashMap<>();
            columnRow.put("formFieldId", fieldId.longValue());
            columnRow.put("columnKey", column.isObject() ? jsons.text(column, "key", "column-" + i) : column.asText());
            columnRow.put("columnLabel", column.isObject() ? jsons.text(column, "label", column.path("key").asText()) : column.asText());
            columnRow.put("columnType", column.isObject() ? jsons.text(column, "type", null) : null);
            columnRow.put("sortOrder", i);
            mapper.insertFormFieldColumn(columnRow);
        }
    }

    private String businessFieldKey(JsonNode field) {
        JsonNode value = field.path("businessField");
        String key = value.isObject() ? jsons.text(value, "key", "") : value.asText("");
        key = key == null ? "" : key.trim();
        return key.isBlank() ? null : key;
    }

    /** 写入一份流程版本的节点、角色和条件。 */
    public void writeFlow(Long versionId, JsonNode flow, String organizationId) {
        Map<String, String> roleKeys = roleKeys(organizationId);
        JsonNode nodes = flow.path("nodes");
        for (int nodeIndex = 0; nodes.isArray() && nodeIndex < nodes.size(); nodeIndex++) {
            JsonNode node = nodes.get(nodeIndex);
            String type = ConfigCodes.nodeType(jsons.text(node, "type", "approver"));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("flowVersionId", versionId);
            row.put("nodeKey", jsons.text(node, "id", "flow-node-" + nodeIndex));
            row.put("nodeName", jsons.text(node, "name", "审批节点" + (nodeIndex + 1)));
            row.put("nodeType", type);
            row.put("sortOrder", nodeIndex);
            row.put("signRule", "SIGN".equals(type) ? jsons.text(node, "rule", "all") : null);
            row.put("conditionLogic", "CONDITION".equals(type) ? jsons.text(node, "logic", "AND") : null);
            row.put("yesRouteLabel", "CONDITION".equals(type) ? jsons.text(node, "yesRoute", "是") : null);
            row.put("noRouteLabel", "CONDITION".equals(type) ? jsons.text(node, "noRoute", "否") : null);
            mapper.insertFlowNode(row);
            Number nodeId = (Number) row.get("flowNodeId");
            if (nodeId == null) continue;

            if ("APPROVER".equals(type)) {
                writeRole(nodeId.longValue(), "APPROVER", jsons.text(node, "role", ""), 0, roleKeys);
            } else if ("SIGN".equals(type)) {
                JsonNode roles = node.path("roles");
                for (int i = 0; roles.isArray() && i < roles.size(); i++) {
                    writeRole(nodeId.longValue(), "SIGN", roles.get(i).asText(), i, roleKeys);
                }
            } else if ("CONDITION".equals(type)) {
                writeRole(nodeId.longValue(), "YES", jsons.text(node, "yesRole", ""), 0, roleKeys);
                writeRole(nodeId.longValue(), "NO", jsons.text(node, "noRole", ""), 0, roleKeys);
                JsonNode conditions = node.path("conditions");
                for (int i = 0; conditions.isArray() && i < conditions.size(); i++) {
                    JsonNode condition = conditions.get(i);
                    String fieldLabel = jsons.text(condition, "field", "");
                    String fieldCode = ConfigCodes.fieldCode(fieldLabel);
                    Map<String, Object> conditionRow = new LinkedHashMap<>();
                    conditionRow.put("flowNodeId", nodeId.longValue());
                    conditionRow.put("fieldCode", fieldCode);
                    conditionRow.put("fieldLabelSnapshot", fieldLabel.isBlank() ? ConfigCodes.fieldLabel(fieldCode, null) : fieldLabel);
                    conditionRow.put("operatorCode", ConfigCodes.operatorCode(jsons.text(condition, "operator", "")));
                    conditionRow.put("compareValue", jsons.text(condition, "value", ""));
                    conditionRow.put("valueType", ConfigCodes.valueType(fieldCode, condition.path("value").asText(null)));
                    conditionRow.put("sortOrder", i);
                    mapper.insertFlowCondition(conditionRow);
                }
            }
        }
    }

    private void writeRole(Long nodeId, String assignmentType, String roleName, int sortOrder,
                           Map<String, String> roleKeys) {
        if (roleName == null || roleName.isBlank()) return;
        String roleKey = roleKeys.getOrDefault(roleName, roleName);
        if (!roleKeys.containsValue(roleKey)) {
            throw ApiException.badRequest("审批角色不存在或已停用：" + roleName);
        }
        Map<String, Object> roleRow = new LinkedHashMap<>();
        roleRow.put("flowNodeId", nodeId);
        roleRow.put("assignmentType", assignmentType);
        roleRow.put("roleKey", roleKey);
        roleRow.put("roleNameSnapshot", roleName);
        roleRow.put("sortOrder", sortOrder);
        mapper.insertFlowNodeRole(roleRow);
    }

    private Map<String, String> roleKeys(String organizationId) {
        Map<String, String> result = new HashMap<>();
        List<Map<String, Object>> roles = mapper.selectRoles(organizationId == null ? "1" : organizationId);
        for (Map<String, Object> role : roles) {
            Object key = role.get("roleKey");
            Object name = role.get("roleName");
            if (key != null) result.put(key.toString(), key.toString());
            if (key != null && name != null) result.put(name.toString(), key.toString());
        }
        return result;
    }

    /** 写入分组模板。 */
    public void writeTemplate(JsonNode template, String actorId) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("templateId", jsons.text(template, "id", "template-" + System.nanoTime()));
        row.put("templateName", jsons.text(template, "name", "未命名模板"));
        row.put("formKey", jsons.text(template, "formId", null));
        row.put("sortOrder", 0);
        row.put("updatedBy", actorId == null ? "system" : actorId);
        mapper.insertFormTemplate(row);
        String templateId = row.get("templateId").toString();

        JsonNode fields = template.path("fields");
        for (int i = 0; fields.isArray() && i < fields.size(); i++) {
            JsonNode field = fields.get(i);
            Map<String, Object> fieldRow = new LinkedHashMap<>();
            fieldRow.put("templateId", templateId);
            fieldRow.put("fieldKey", jsons.text(field, "key", "field_" + i));
            fieldRow.put("fieldLabel", jsons.text(field, "label", "未命名字段"));
            fieldRow.put("componentType", jsons.text(field, "type", "text"));
            fieldRow.put("isRequired", field.path("required").asBoolean(false) ? 1 : 0);
            fieldRow.put("gridWidth", (int) jsons.number(field, "width", 12));
            fieldRow.put("showWhenLinked", field.path("showWhenLinked").asBoolean(false) ? 1 : 0);
            fieldRow.put("sortOrder", i);
            mapper.insertFormTemplateField(fieldRow);
        }
    }

    private BigDecimal decimalOrNull(JsonNode value) {
        if (value == null || value.isMissingNode() || value.isNull() || value.asText().isBlank()) return null;
        try { return new BigDecimal(value.asText().replace(",", "")); }
        catch (NumberFormatException ignored) { return null; }
    }
}
