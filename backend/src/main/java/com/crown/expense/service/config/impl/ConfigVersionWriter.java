/**
 * 把设计器 JSON 写入关系化配置表。
 *
 * 表单设计器保存时使用这里的解析逻辑，将嵌套配置写入关系表。
 */
package com.crown.expense.service.config.impl;


import com.crown.expense.common.Java8Compat;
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
        row.put("componentType", supportedComponentType(field));
        row.put("valueType", jsons.text(field, "valueType", null));
        row.put("isRequired", field.path("required").asBoolean(false) ? 1 : 0);
        row.put("gridWidth", (int) jsons.number(field, "width", 12));
        row.put("placeholder", jsons.text(field, "placeholder", null));
        row.put("dataSource", jsons.text(field, "dataSource", null));
        row.put("dictionaryKey", jsons.text(field, "dictionary", null));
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
    }

    private String supportedComponentType(JsonNode field) {
        String type = jsons.text(field, "type", "text");
        if ("table".equals(type)) {
            throw ApiException.badRequest("表格控件已移除，请更换或删除该控件");
        }
        return type;
    }


    /** 写入一份流程版本的节点、角色和条件。 */
    public void writeFlow(Long versionId, JsonNode flow, String organizationId) {
        Map<String, String> roleKeys = new HashMap<>();
        Map<String, String> roleNames = new HashMap<>();
        for (Map<String, Object> role : mapper.selectRoles(organizationId == null ? "1" : organizationId)) {
            String id = (String) role.get("roleKey");
            String name = (String) role.get("roleName");
            if (id == null) continue;
            roleKeys.put(id, id);
            if (name != null) {
                roleKeys.putIfAbsent(name, id);
                roleNames.put(id, name);
            }
        }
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
                writeSignRoles(nodeId.longValue(), node, roleKeys, roleNames);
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
                    conditionRow.put("fieldLabelSnapshot", Java8Compat.isBlank(fieldLabel) ? ConfigCodes.fieldLabel(fieldCode, null) : fieldLabel);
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
        if (roleName == null || Java8Compat.isBlank(roleName)) return;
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

    private void writeSignRoles(long nodeId, JsonNode node, Map<String, String> roleKeys, Map<String, String> roleNames) {
        String rule = node.path("rule").asText("all");
        if (!"all".equals(rule) && !"any".equals(rule)) {
            throw ApiException.badRequest("会签通过规则无效");
        }
        JsonNode ids = node.path("roleKeys");
        boolean byId = ids.isArray() && !ids.isEmpty();
        JsonNode configured = byId ? ids : node.path("roles");
        if (!configured.isArray() || configured.size() < 2) {
            throw ApiException.badRequest("会签至少需要两个不同的启用角色");
        }
        Set<String> distinct = new HashSet<>();
        for (int i = 0; i < configured.size(); i++) {
            String value = configured.get(i).asText("");
            String id = byId ? value : roleKeys.get(value);
            String name = roleNames.get(id);
            if (name == null) throw ApiException.badRequest("会签角色不存在或已停用：" + value);
            if (!distinct.add(id)) throw ApiException.badRequest("会签角色不能重复：" + name);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("flowNodeId", nodeId);
            row.put("assignmentType", "SIGN");
            row.put("roleKey", id);
            row.put("roleNameSnapshot", name);
            row.put("sortOrder", i);
            mapper.insertFlowNodeRole(row);
        }
    }

    /** 写入分组模板。 */
    public void writeTemplate(JsonNode template, String actorId, int sortOrder) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("templateId", jsons.text(template, "id", "template-" + System.nanoTime()));
        row.put("templateName", jsons.text(template, "name", "未命名模板"));
        row.put("formKey", jsons.text(template, "formId", null));
        row.put("sortOrder", sortOrder);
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
            fieldRow.put("componentType", supportedComponentType(field));
            fieldRow.put("isRequired", field.path("required").asBoolean(false) ? 1 : 0);
            fieldRow.put("gridWidth", (int) jsons.number(field, "width", 12));
            fieldRow.put("showWhenLinked", field.path("showWhenLinked").asBoolean(false) ? 1 : 0);
            fieldRow.put("sortOrder", i);
            mapper.insertFormTemplateField(fieldRow);
        }
    }

    private BigDecimal decimalOrNull(JsonNode value) {
        if (value == null || value.isMissingNode() || value.isNull() || Java8Compat.isBlank(value.asText())) return null;
        try { return new BigDecimal(value.asText().replace(",", "")); }
        catch (NumberFormatException ignored) { return null; }
    }
}
