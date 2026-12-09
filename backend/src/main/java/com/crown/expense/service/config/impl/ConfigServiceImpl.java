/**
 * 业务服务实现：执行业务规则，并通过 Mapper 访问数据。
 */
package com.crown.expense.service.config.impl;

import com.crown.expense.dao.config.ConfigMapper;
import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.security.Actor;
import com.crown.expense.service.config.ConfigService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ConfigServiceImpl implements ConfigService {
    private final ConfigMapper mapper;
    private final Jsons jsons;

    public ConfigServiceImpl(ConfigMapper mapper, Jsons jsons) {
        this.mapper = mapper;
        this.jsons = jsons;
    }

    /** 执行业务处理；关键参数：active。 */
    @Override
    @Transactional
    public JsonNode catalog(boolean active) {
        List<Map<String, Object>> rows = mapper.selectCatalogNodes();
        if (rows.isEmpty()) {
            // Import the previous JSON tree once, so existing installations keep their configuration.
            List<String> legacy = mapper.selectLegacyCatalog(active);
            JsonNode initial = legacy.isEmpty() ? defaultCatalog() : jsons.parse(legacy.get(0));
            saveCatalogRows(initial);
            rows = mapper.selectCatalogNodes();
        }
        return buildCatalog(rows, mapper.selectAccountMappings());
    }

    @Transactional
    /** 创建或保存数据；关键参数：catalog、actor。 */
    @Override
    public JsonNode saveCatalog(JsonNode catalog, Actor actor) {
        JsonNode normalized = catalog == null || !catalog.isArray() ? jsons.mapper().createArrayNode() : catalog;
        saveCatalogRows(normalized);
        return normalized;
    }

    @Transactional
    /** 执行业务处理；关键参数：actor。 */
    @Override
    public long activateCatalog(Actor actor) {
        // The normalized catalog has a single current tree; saving it makes changes effective immediately.
        return 1L;
    }

    /** 仅更新请求指定的单条映射，目录读取与合并在后端完成。 */
    @Override
    @Transactional
    public JsonNode saveAccountMapping(String formId, String mappingId, JsonNode mapping, Actor actor) {
        if (mapping == null || !mapping.isObject()) throw ApiException.badRequest("科目映射内容不能为空");
        JsonNode catalog = catalog(false);
        Match match = find(catalog, formId, new ArrayList<>());
        if (match == null || !"form".equals(match.node().path("kind").asText())) throw ApiException.notFound("单据表单不存在");
        JsonNode auxiliary = mapping.path("auxiliaryAccounting").isArray()
                ? mapping.path("auxiliaryAccounting") : mapping.path("auxiliary");
        if ("REIMBURSEMENT".equals(match.node().path("family").asText())
                && !match.node().path("other").path("needDetail").asBoolean(false)
                && (hasAux(auxiliary, "银行账号") || hasAux(auxiliary, "银行卡"))) {
            throw ApiException.badRequest("请先在单据其他配置中开启关联付款，再勾选银行账号辅助核算");
        }
        ObjectNode saved = jsons.object(mapping);
        saved.put("id", mappingId);
        saved.put("feeType", match.node().path("name").asText());
        Map<String, Object> row = mappingRow(saved, formId, 0);
        mapper.deleteAccountMapping(formId, mappingId);
        mapper.insertAccountMapping(row);
        return saved;
    }

    /** 删除单条科目映射并发布目录。 */
    @Override
    @Transactional
    public void deleteAccountMapping(String formId, String mappingId, Actor actor) {
        JsonNode catalog = catalog(false);
        Match match = find(catalog, formId, new ArrayList<>());
        if (match == null || !"form".equals(match.node().path("kind").asText())) throw ApiException.notFound("单据表单不存在");
        if (mapper.deleteAccountMapping(formId, mappingId) == 0) throw ApiException.notFound("科目映射不存在");
    }

    /** 将接口收到的树拆成节点行和科目映射行后整体保存。 */
    private void saveCatalogRows(JsonNode catalog) {
        mapper.deleteCatalogNodes();
        if (catalog != null && catalog.isArray()) {
            for (JsonNode node : catalog) insertNode(node, null, 0);
        }
        // Keep an empty legacy row as a migration marker so an intentionally empty tree stays empty.
        mapper.markCatalogNormalized();
    }

    private void insertNode(JsonNode source, String parentId, int order) {
        String id = jsons.text(source, "id", null);
        if (id == null) throw ApiException.badRequest("菜单或表单节点缺少 id");
        JsonNode other = source.path("other");
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("nodeId", id); row.put("parentNodeId", parentId);
        row.put("nodeName", jsons.text(source, "name", id));
        row.put("nodeKind", "form".equals(source.path("kind").asText()) ? "FORM" : "FOLDER");
        row.put("documentFamily", jsons.text(source, "family", null));
        row.put("formConfigId", nullableLong(source.path("formConfigId")));
        row.put("flowConfigId", nullableLong(source.path("flowConfigId")));
        row.put("sortOrder", order); row.put("enabled", source.path("enabled").asBoolean(true) ? 1 : 0);
        row.put("publishStatus", jsons.text(source, "status", null));
        row.put("ownForm", source.path("ownForm").asBoolean(true) ? 1 : 0);
        row.put("ownFlow", source.path("ownFlow").asBoolean(true) ? 1 : 0);
        row.put("needInvoice", other.path("needInvoice").asBoolean(false) ? 1 : 0);
        row.put("needPaymentDetail", other.path("needDetail").asBoolean(false) ? 1 : 0);
        row.put("needApplicationContent", other.path("needApplicationContent").asBoolean(true) ? 1 : 0);
        row.put("requirePreapproval", other.path("requirePreapproval").asBoolean(false) ? 1 : 0);
        row.put("projectBudgetControl", other.path("projectBudgetControl").asBoolean(false) ? 1 : 0);
        row.put("preapprovalFormIdsJson", jsons.write(source.path("preapprovalFormIds").isArray() ? source.path("preapprovalFormIds") : jsons.mapper().createArrayNode()));
        mapper.insertCatalogNode(row);
        if ("FORM".equals(row.get("nodeKind"))) {
            JsonNode mappings = source.path("accountMappings");
            for (int i = 0; mappings.isArray() && i < mappings.size(); i++) {
                mapper.insertAccountMapping(mappingRow(mappings.get(i), id, i));
            }
        }
        JsonNode children = source.path("children");
        for (int i = 0; children.isArray() && i < children.size(); i++) insertNode(children.get(i), id, i);
    }

    private Map<String, Object> mappingRow(JsonNode source, String formId, int order) {
        JsonNode auxiliary = source.path("auxiliaryAccounting").isArray() ? source.path("auxiliaryAccounting") : source.path("auxiliary");
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("mappingId", jsons.text(source, "id", java.util.UUID.randomUUID().toString()));
        row.put("formNodeId", formId); row.put("accountSetCode", jsons.text(source, "accountSetCode", null));
        row.put("departmentFeeCategory", jsons.text(source, "departmentFeeCategory", ""));
        row.put("subjectCode", jsons.text(source, "subjectCode", "")); row.put("subjectName", jsons.text(source, "subjectName", ""));
        row.put("auxiliaryPerson", hasAux(auxiliary, "员工") || hasAux(auxiliary, "个人") ? 1 : 0); row.put("auxiliaryDepartment", hasAux(auxiliary, "部门") ? 1 : 0);
        row.put("auxiliaryProject", hasAux(auxiliary, "项目") ? 1 : 0); row.put("auxiliarySupplier", hasAux(auxiliary, "供应商") ? 1 : 0);
        row.put("auxiliaryContract", hasAux(auxiliary, "合同") ? 1 : 0); row.put("auxiliaryBankCard", hasAux(auxiliary, "银行账号") || hasAux(auxiliary, "银行卡") ? 1 : 0);
        row.put("auxiliaryBusinessPerson", hasAux(auxiliary, "业务员") ? 1 : 0); row.put("sortOrder", order);
        return row;
    }

    private boolean hasAux(JsonNode values, String expected) {
        if (!values.isArray()) return false;
        for (JsonNode value : values) if (expected.equals(value.asText())) return true;
        return false;
    }

    private JsonNode buildCatalog(List<Map<String, Object>> nodes, List<Map<String, Object>> mappings) {
        Map<String, ObjectNode> byId = new LinkedHashMap<>();
        Map<String, ArrayNode> mappingsByNode = new LinkedHashMap<>();
        for (Map<String, Object> row : mappings) {
            ObjectNode item = jsons.mapper().createObjectNode();
            item.put("id", value(row, "mapping_id")); item.put("accountSetCode", value(row, "account_set_code"));
            item.put("departmentFeeCategory", value(row, "department_fee_category"));
            item.put("subjectCode", value(row, "subject_code")); item.put("subjectName", value(row, "subject_name"));
            ArrayNode auxiliary = item.putArray("auxiliaryAccounting");
            addAux(auxiliary, row, "auxiliary_supplier", "供应商"); addAux(auxiliary, row, "auxiliary_department", "部门");
            addAux(auxiliary, row, "auxiliary_person", "员工");
            addAux(auxiliary, row, "auxiliary_project", "项目"); addAux(auxiliary, row, "auxiliary_bank_card", "银行账号");
            addAux(auxiliary, row, "auxiliary_business_person", "业务员");
            mappingsByNode.computeIfAbsent(value(row, "form_node_id"), ignored -> jsons.mapper().createArrayNode()).add(item);
        }
        for (Map<String, Object> row : nodes) {
            ObjectNode node = jsons.mapper().createObjectNode();
            String id = value(row, "node_id"); String kind = "FORM".equals(value(row, "node_kind")) ? "form" : "folder";
            node.put("id", id); node.put("name", value(row, "node_name")); node.put("kind", kind);
            node.put("enabled", bool(row, "enabled")); node.put("ownForm", bool(row, "own_form")); node.put("ownFlow", bool(row, "own_flow"));
            String family = value(row, "document_family"); if (family != null) node.put("family", family);
            String status = value(row, "publish_status"); if (status != null) node.put("status", status);
            String formConfigId = value(row, "form_config_id"); if (formConfigId != null) node.put("formConfigId", Long.valueOf(formConfigId));
            String flowConfigId = value(row, "flow_config_id"); if (flowConfigId != null) node.put("flowConfigId", Long.valueOf(flowConfigId));
            if ("form".equals(kind)) {
                node.put("formId", id);
                ObjectNode other = node.putObject("other");
                other.put("needInvoice", bool(row, "need_invoice")); other.put("needDetail", bool(row, "need_payment_detail"));
                other.put("needApplicationContent", bool(row, "need_application_content"));
                other.put("requirePreapproval", bool(row, "require_preapproval")); other.put("projectBudgetControl", bool(row, "project_budget_control"));
                node.set("preapprovalFormIds", parseJsonArray(row.get("preapproval_form_ids_json")));
                ArrayNode nodeMappings = mappingsByNode.getOrDefault(id, jsons.mapper().createArrayNode());
                for (JsonNode mapping : nodeMappings) ((ObjectNode) mapping).put("feeType", node.path("name").asText());
                node.set("accountMappings", nodeMappings);
            } else node.putArray("children");
            byId.put(id, node);
        }
        ArrayNode roots = jsons.mapper().createArrayNode();
        for (Map<String, Object> row : nodes) {
            ObjectNode node = byId.get(value(row, "node_id")); String parent = value(row, "parent_node_id");
            if (parent == null || !byId.containsKey(parent)) roots.add(node);
            else byId.get(parent).withArray("children").add(node);
        }
        return roots;
    }

    private void addAux(ArrayNode output, Map<String, Object> row, String key, String label) {
        if (bool(row, key)) output.add(label);
    }
    private boolean bool(Map<String, Object> row, String key) { Object value = row.get(key); return value instanceof Boolean b ? b : value != null && ((Number) value).intValue() != 0; }
    private String value(Map<String, Object> row, String key) { Object value = row.get(key); return value == null ? null : value.toString(); }
    private ArrayNode parseJsonArray(Object value) { return value == null ? jsons.mapper().createArrayNode() : jsons.array(jsons.parse(value.toString())); }
    private Long nullableLong(JsonNode value) {
        if (value == null || value.isNull() || value.asText().isBlank()) return null;
        try { return Long.valueOf(value.asText()); } catch (NumberFormatException ignored) { return null; }
    }

    /** 执行业务处理；关键参数：key、version。 */
    @Override
    public JsonNode form(String key, Long version) {
        String resolved = resolveConfigKey(key, "form");
        long selectedVersion = version == null ? activeVersionId(key, "form") : version;
        JsonNode row = selectedVersion == 1L ? null : byVersion("form", resolved, selectedVersion);
        if (version != null && selectedVersion != 1L && row == null) throw ApiException.notFound("指定的表单版本不存在");
        if (row != null) return row;
        String defaultKey = inheritsFromParent(key, "form") ? resolved : key;
        return defaultFormForNode(defaultKey, familyOf(key));
    }

    /** 执行业务处理；关键参数：key。 */
    @Override
    public JsonNode flow(String key) {
        String resolved = resolveConfigKey(key, "flow");
        long selectedVersion = activeVersionId(key, "flow");
        JsonNode row = selectedVersion == 1L ? null : byVersion("flow", resolved, selectedVersion);
        if (row != null) return row;
        return inheritsFromParent(key, "flow") ? defaultFlow(resolved, resolved) : defaultFlow(key, key);
    }

    /** 执行业务处理；关键参数：key。 */
    @Override
    public JsonNode ownForm(String key) { return ownConfig(key, "form"); }

    /** 执行业务处理；关键参数：key。 */
    @Override
    public JsonNode ownFlow(String key) { return ownConfig(key, "flow"); }

    /** 执行业务处理；关键参数：key、kind。 */
    private JsonNode ownConfig(String key, String kind) {
        String configKey = resolveConfigKey(key, kind);
        long version = activeVersionId(key, kind);
        JsonNode row = version == 1L ? null : byVersion(kind, configKey, version);
        if (row != null) return row;
        return "form".equals(kind) ? defaultFormForNode(configKey, familyOf(key)) : defaultFlow(configKey, configKey);
    }

    @Transactional
    /** 执行业务处理；关键参数：kind、key、value、actor。 */
    @Override
    public long publish(String kind, String key, JsonNode value, Actor actor) {
        int next = mapper.nextVersion(kind, key);
        ObjectNode config = jsons.object(value);
        String versionField = "form".equals(kind) ? "formVersionId" : "flowVersionId";
        config.put(versionField, next);
        mapper.insertVersion(kind, key, next, jsons.write(config), actor.id());
        Long versionId = mapper.lastInsertId();
        if (versionId == null) throw new IllegalStateException("配置版本号生成失败");
        config.put(versionField, versionId);
        mapper.updateVersionJson(jsons.write(config), versionId);
        return versionId;
    }

    /** 执行业务处理；关键参数：kind、key。 */
    @Override
    public JsonNode latest(String kind, String key) {
        List<String> values = mapper.latestVersion(kind, key);
        return values.isEmpty() ? null : jsons.parse(values.get(0));
    }

    /** 执行业务处理；关键参数：kind、key、version。 */
    @Override
    public JsonNode byVersion(String kind, String key, Long version) {
        // version_id is globally unique. Historical reads must not resolve through
        // today's inheritance tree, which may differ from the tree at submission time.
        List<String> values = mapper.version(kind, version);
        return values.isEmpty() ? null : jsons.parse(values.get(0));
    }

    /** 执行业务处理；关键参数：requested、kind。 */
    @Override
    public String resolveConfigKey(String requested, String kind) {
        JsonNode tree = catalog(true);
        Match match = find(tree, requested, new ArrayList<>());
        if (match == null) return requested;
        if (!inheritsFromParent(match, kind)) {
            return jsons.text(match.node(), "formId", match.node().path("id").asText(requested));
        }
        String ownField = "form".equals(kind) ? "ownForm" : "ownFlow";
        for (int i = match.ancestors().size() - 2; i >= 0; i--) {
            JsonNode ancestor = match.ancestors().get(i);
            if (ancestor.path(ownField).asBoolean(false)) return jsons.text(ancestor, "formId", ancestor.path("id").asText(requested));
        }
        // If every parent inherits, the outermost folder supplies the default.
        JsonNode root = match.ancestors().get(0);
        return jsons.text(root, "formId", root.path("id").asText(requested));
    }

    /** 执行业务处理；关键参数：requested、kind。 */
    private boolean inheritsFromParent(String requested, String kind) {
        return inheritsFromParent(find(catalog(true), requested, new ArrayList<>()), kind);
    }

    /** 执行业务处理；关键参数：match、kind。 */
    private boolean inheritsFromParent(Match match, String kind) {
        if (match == null || match.ancestors().size() <= 1) return false;
        String ownField = "form".equals(kind) ? "ownForm" : "ownFlow";
        if (match.node().hasNonNull(ownField)) return !match.node().path(ownField).asBoolean(false);
        // Missing inheritance flags default to the node's own configuration.
        return false;
    }

    /** 执行业务处理；关键参数：requested、kind。 */
    private long activeVersionId(String requested, String kind) {
        Match match = find(catalog(true), requested, new ArrayList<>());
        String versionField = "form".equals(kind) ? "activeFormVersionId" : "activeFlowVersionId";
        // Older JSON catalogs may still carry an explicit version reference.
        if (match != null && match.node().hasNonNull(versionField)) return match.node().path(versionField).asLong(1L);
        // The normalized tree does not store version ids; use the latest published configuration.
        String configKey = resolveConfigKey(requested, kind);
        JsonNode latest = latest(kind, configKey);
        String configVersionField = "form".equals(kind) ? "formVersionId" : "flowVersionId";
        return latest == null ? 1L : latest.path(configVersionField).asLong(1L);
    }

    /** 执行业务处理；无输入参数。 */
    @Override
    public List<JsonNode> templates() {
        Integer saved = mapper.templateStateExists();
        if (saved != null && saved > 0) {
            return mapper.savedTemplates().stream().map(jsons::parse).toList();
        }
        List<JsonNode> result = mapper.defaultTemplates().stream().map(jsons::parse).toList();
        if (result.isEmpty()) throw defaultsNotInitialized("template", "*");
        return result;
    }

    /** 执行业务处理；无输入参数。 */
    @Override
    public JsonNode ledgerSubjects() {
        List<Map<String, Object>> rows = mapper.ledgerSubjects();
        Map<String, String> namesByCode = new HashMap<>();
        for (Map<String, Object> row : rows) {
            namesByCode.put(String.valueOf(row.get("code")), String.valueOf(row.get("name")));
        }

        ArrayNode result = jsons.mapper().createArrayNode();
        for (Map<String, Object> row : rows) {
            String code = String.valueOf(row.get("code"));
            String name = String.valueOf(row.get("name"));
            for (int parentLength = code.length() - 2; parentLength >= 4; parentLength -= 2) {
                String parentName = namesByCode.get(code.substring(0, parentLength));
                if (parentName != null && !parentName.isBlank()) name = parentName + "┆" + name;
            }
            ObjectNode subject = result.addObject();
            subject.put("code", code);
            subject.put("name", name);
            subject.put("availableAuxiliaryAccounting", String.valueOf(row.get("availableAuxiliaryAccounting")));
            subject.put("balanceDirection", String.valueOf(row.get("balanceDirection")));
            subject.put("subjectAttributeName", String.valueOf(row.get("subjectAttributeName")));
        }
        return result;
    }

    @Transactional
    /** 创建或保存数据；关键参数：values、actor。 */
    @Override
    public void saveTemplates(JsonNode values, Actor actor) {
        mapper.markTemplatesSaved(actor.id());
        mapper.deleteTemplates();
        if (values != null && values.isArray()) for (JsonNode value : values) {
            String id = jsons.text(value, "id", java.util.UUID.randomUUID().toString());
            mapper.insertTemplate(id, jsons.write(value), actor.id());
        }
    }

    /** 执行业务处理；关键参数：node、ancestors。 */
    private record Match(JsonNode node, List<JsonNode> ancestors) { }

    /** 查询数据；关键参数：nodes、id、ancestors。 */
    private Match find(JsonNode nodes, String id, List<JsonNode> ancestors) {
        if (nodes == null || !nodes.isArray()) return null;
        for (JsonNode node : nodes) {
            List<JsonNode> path = new ArrayList<>(ancestors); path.add(node);
            if (id.equals(node.path("id").asText()) || id.equals(node.path("formId").asText())) return new Match(node, path);
            Match child = find(node.path("children"), id, path);
            if (child != null) return child;
        }
        return null;
    }

    /** 执行业务处理；关键参数：id。 */
    private String familyOf(String id) {
        Match match = find(catalog(true), id, new ArrayList<>());
        if (match != null) return jsons.text(match.node(), "family", match.ancestors().get(0).path("id").asText());
        return id;
    }

    /** 执行业务处理；无输入参数。 */
    private JsonNode defaultCatalog() {
        return standardDefault("catalog", "default");
    }

    /** 执行业务处理；关键参数：key、family。 */
    private JsonNode defaultFormForNode(String key, String family) {
        Match match = find(catalog(true), key, new ArrayList<>());
        if (match != null && "folder".equals(match.node().path("kind").asText())) {
            return defaultFolderForm(family);
        }
        return defaultForm(key, key, family);
    }

    /** 执行业务处理；关键参数：family。 */
    private JsonNode defaultFolderForm(String family) {
        JsonNode configured = findStandardDefault("folder-form", family);
        if (configured == null) configured = findStandardDefault("folder-form", "default");
        if (configured != null) return configured;
        throw defaultsNotInitialized("folder-form", family);
    }

    /** 执行业务处理；关键参数：key、resolved、family。 */
    private JsonNode defaultForm(String key, String resolved, String family) {
        JsonNode configured = findStandardDefault("form", key);
        if (configured == null) configured = findStandardDefault("form", resolved);
        if (configured == null) configured = findStandardDefault("form", family);
        if (configured != null) return configured;
        throw defaultsNotInitialized("form", key);
    }

    /** 执行业务处理；关键参数：key、resolved。 */
    private JsonNode defaultFlow(String key, String resolved) {
        JsonNode configured = findStandardDefault("flow", key);
        if (configured == null) configured = findStandardDefault("flow", resolved);
        if (configured == null) configured = findStandardDefault("flow", familyOf(key));
        if (configured != null) return configured;
        throw defaultsNotInitialized("flow", key);
    }

    /** 执行业务处理；关键参数：kind、key。 */
    private JsonNode standardDefault(String kind, String key) {
        JsonNode value = findStandardDefault(kind, key);
        if (value != null) return value;
        throw defaultsNotInitialized(kind, key);
    }

    /** 查询数据；关键参数：kind、key。 */
    private JsonNode findStandardDefault(String kind, String key) {
        if (key == null || key.isBlank()) return null;
        List<String> rows = mapper.standardDefault(kind, key);
        return rows.isEmpty() ? null : jsons.parse(rows.get(0));
    }

    /** 执行业务处理；关键参数：kind、key。 */
    private ApiException defaultsNotInitialized(String kind, String key) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                "数据库未初始化标准配置默认值：" + kind + "/" + key + "，请执行 sql/insert-all-data.sql");
    }
}
