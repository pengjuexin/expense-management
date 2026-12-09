/**
 * 业务服务实现：配置目录、表单、流程和模板的关系化读写。
 *
 * 设计器接口仍返回原有嵌套 JSON，数据库存储已经拆成可查询的业务表；
 * 迁移期通过 config_json / legacy_json 保留回滚能力。
 */
package com.crown.expense.service.config.impl;

import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.dao.config.ConfigMapper;
import com.crown.expense.security.Actor;
import com.crown.expense.service.config.ConfigService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ConfigServiceImpl implements ConfigService {
    private static final Logger log = LoggerFactory.getLogger(ConfigServiceImpl.class);
    private static final String MIGRATION_KEY = "config-relational-v1";

    private final ConfigMapper mapper;
    private final Jsons jsons;
    private final ConfigVersionWriter versionWriter;
    private final TransactionTemplate transactionTemplate;

    public ConfigServiceImpl(ConfigMapper mapper, Jsons jsons, ConfigVersionWriter versionWriter,
                             TransactionTemplate transactionTemplate) {
        this.mapper = mapper;
        this.jsons = jsons;
        this.versionWriter = versionWriter;
        this.transactionTemplate = transactionTemplate;
    }

    /**
     * 首次启动时把 config_default / 旧 config_version 迁移到关系表。
     * 新表尚未创建时只记录告警，运行时仍可回退到旧 JSON。
     */
    @PostConstruct
    public void migrateLegacyConfigs() {
        try {
            Integer done = mapper.migrationExists(MIGRATION_KEY);
            if (done != null && done > 0) return;
            transactionTemplate.executeWithoutResult(status -> migrateLegacyConfigsInTransaction());
        } catch (Exception exception) {
            log.warn("配置关系化迁移未执行（可能尚未执行新表 DDL）：{}", exception.getMessage());
        }
    }

    private void migrateLegacyConfigsInTransaction() {
        Integer done = mapper.migrationExists(MIGRATION_KEY);
        if (done != null && done > 0) return;
        List<Map<String, Object>> defaults = mapper.selectDefaultConfigs();
        migrateDefaults(defaults);
        migrateExistingVersions();
        migrateTemplates(defaults);
        migratePreapprovalForms();
        assignNodePointers();
        mapper.markMigration(MIGRATION_KEY);
        log.info("配置关系化迁移完成：defaults={}", defaults.size());
    }

    private void migrateDefaults(List<Map<String, Object>> defaults) {
        for (Map<String, Object> row : defaults) {
            String kind = string(row, "configKind");
            String key = string(row, "configKey");
            if ("template".equals(kind)) continue;
            if (!"form".equals(kind) && !"folder-form".equals(kind) && !"flow".equals(kind)) continue;
            Map<String, Object> existing = mapper.selectSystemVersion(kind, key);
            if (existing != null) continue;
            JsonNode value = jsons.parse(string(row, "configJson"));
            Long versionId = insertVersion(kind, key, value, true, "system");
            if ("flow".equals(kind)) versionWriter.writeFlow(versionId, value, "1");
            else versionWriter.writeForm(versionId, value);
        }
    }

    private void migrateExistingVersions() {
        for (Map<String, Object> row : mapper.selectVersionRows()) {
            Long versionId = longValue(row.get("versionId"));
            if (versionId == null) continue;
            String kind = string(row, "configKind");
            String json = string(row, "configJson");
            if (!"form".equals(kind) && !"folder-form".equals(kind) && !"flow".equals(kind)) continue;
            JsonNode value = jsons.parse(json);
            if ("flow".equals(kind)) {
                if (!mapper.selectFlowNodes(versionId).isEmpty()) continue;
                versionWriter.writeFlow(versionId, value, "1");
            } else {
                if (!mapper.selectFormGroups(versionId).isEmpty() || !mapper.selectFormFields(versionId).isEmpty()) continue;
                versionWriter.writeForm(versionId, value);
            }
        }
    }

    private void migrateTemplates(List<Map<String, Object>> defaults) {
        if (!mapper.selectFormTemplates().isEmpty()) return;
        List<String> saved = mapper.savedTemplates();
        if (!saved.isEmpty()) {
            for (String json : saved) versionWriter.writeTemplate(jsons.parse(json), "system");
            return;
        }
        for (Map<String, Object> row : defaults) {
            if ("template".equals(string(row, "configKind"))) {
                versionWriter.writeTemplate(jsons.parse(string(row, "configJson")), "system");
            }
        }
    }

    private void migratePreapprovalForms() {
        if (!mapper.selectPreapprovalForms().isEmpty()) return;
        for (Map<String, Object> row : mapper.selectCatalogNodes()) {
            String nodeId = string(row, "node_id");
            String raw = string(row, "preapproval_form_ids_json");
            if (nodeId == null || raw == null || raw.isBlank()) continue;
            JsonNode ids = jsons.parse(raw);
            if (!ids.isArray()) continue;
            for (int i = 0; i < ids.size(); i++) {
                String formId = ids.get(i).asText("");
                if (!formId.isBlank()) mapper.insertNodePreapprovalForm(nodeId, formId, i);
            }
        }
    }

    private void assignNodePointers() {
        List<Map<String, Object>> nodes = mapper.selectCatalogNodes();
        Map<String, Map<String, Object>> byId = new HashMap<>();
        for (Map<String, Object> node : nodes) byId.put(string(node, "node_id"), node);

        for (Map<String, Object> node : nodes) {
            String nodeId = string(node, "node_id");
            boolean ownForm = bool(node.get("own_form"));
            boolean ownFlow = bool(node.get("own_flow"));
            String kind = string(node, "node_kind");
            String family = familyOfNode(node, byId);

            if (ownForm && longValue(node.get("form_config_id")) == null) {
                Map<String, Object> version = null;
                if ("FORM".equals(kind)) version = mapper.selectSystemVersion("form", nodeId);
                if (version == null) version = mapper.selectSystemVersion("folder-form", nodeId);
                if (version == null && family != null) version = mapper.selectSystemVersion("folder-form", family);
                if (version == null) version = mapper.selectSystemVersion("folder-form", "default");
                Long versionId = longValue(version == null ? null : version.get("versionId"));
                if (versionId != null) mapper.updateNodeFormConfigId(nodeId, versionId);
            }
            if (ownFlow && longValue(node.get("flow_config_id")) == null) {
                Map<String, Object> version = mapper.selectSystemVersion("flow", nodeId);
                if (version == null && family != null) version = mapper.selectSystemVersion("flow", family);
                Long versionId = longValue(version == null ? null : version.get("versionId"));
                if (versionId != null) mapper.updateNodeFlowConfigId(nodeId, versionId);
            }
        }
    }

    /** 查询目录树；兼容旧 JSON 目录的首次导入。 */
    @Override
    @Transactional
    public JsonNode catalog(boolean active) {
        List<Map<String, Object>> rows = mapper.selectCatalogNodes();
        if (rows.isEmpty()) {
            List<String> legacy = mapper.selectLegacyCatalog(active);
            JsonNode initial = legacy.isEmpty() ? defaultCatalog() : jsons.parse(legacy.get(0));
            saveCatalogRows(initial);
            rows = mapper.selectCatalogNodes();
        }
        return buildCatalog(rows, mapper.selectAccountMappings(), mapper.selectPreapprovalForms());
    }

    @Transactional
    @Override
    public JsonNode saveCatalog(JsonNode catalog, Actor actor) {
        JsonNode normalized = catalog == null || !catalog.isArray() ? jsons.mapper().createArrayNode() : catalog;
        saveCatalogRows(normalized);
        return normalized;
    }

    @Override
    @Transactional
    public void renameCatalogNode(String nodeId, String nodeName, Actor actor) {
        if (nodeName == null || nodeName.isBlank()) throw ApiException.badRequest("名称不能为空");
        if (mapper.catalogNodeExists(nodeId) == 0) throw ApiException.notFound("菜单或表单节点不存在");
        mapper.updateCatalogNodeName(nodeId, nodeName.trim());
    }

    @Override
    @Transactional
    public void updateCatalogNodeSettings(String nodeId, JsonNode requested, Actor actor) {
        if (requested == null || !requested.isObject()) throw ApiException.badRequest("节点设置必须是对象");
        Map<String, Object> values = new LinkedHashMap<>();
        putBooleanSetting(requested, values, "enabled");
        putBooleanSetting(requested, values, "needInvoice");
        putBooleanSetting(requested, values, "needDetail");
        putBooleanSetting(requested, values, "needApplicationContent");
        putBooleanSetting(requested, values, "requirePreapproval");
        putBooleanSetting(requested, values, "projectBudgetControl");
        JsonNode allowedForms = requested.get("preapprovalFormIds");
        if (allowedForms != null && !allowedForms.isArray())
            throw ApiException.badRequest("允许关联的事前审批类型必须是数组");
        if (Boolean.FALSE.equals(values.get("requirePreapproval"))) values.put("projectBudgetControl", 0);
        if (!values.isEmpty()) mapper.updateCatalogNodeSettings(nodeId, values);
        if (allowedForms != null) {
            mapper.deleteNodePreapprovalForms(nodeId);
            for (int i = 0; i < allowedForms.size(); i++) {
                String preapprovalNodeId = allowedForms.get(i).asText("").trim();
                if (!preapprovalNodeId.isEmpty()) mapper.insertNodePreapprovalForm(nodeId, preapprovalNodeId, i);
            }
        }
        if (values.isEmpty() && allowedForms == null) throw ApiException.badRequest("没有可更新的节点设置字段");
    }

    private void putBooleanSetting(JsonNode requested, Map<String, Object> values, String field) {
        JsonNode value = requested.get(field);
        if (value == null) return;
        if (!value.isBoolean()) throw ApiException.badRequest(field + " 必须是布尔值");
        values.put(field, value.booleanValue() ? 1 : 0);
    }

    @Override
    public long activateCatalog(Actor actor) {
        return 1L;
    }

    @Override
    @Transactional
    public JsonNode saveAccountMapping(String formId, String mappingId, JsonNode mapping, Actor actor) {
        if (mapping == null || !mapping.isObject()) throw ApiException.badRequest("科目映射内容不能为空");
        JsonNode catalog = catalog(false);
        Match match = find(catalog, formId, new ArrayList<>());
        if (match == null || !"form".equals(match.node().path("kind").asText())) throw ApiException.notFound("单据表单不存在");
        JsonNode auxiliary = mapping.path("auxiliaryAccounting").isArray()
                ? mapping.path("auxiliaryAccounting") : mapping.path("auxiliary");
        if (!match.node().path("other").path("needDetail").asBoolean(false)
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

    @Override
    @Transactional
    public void deleteAccountMapping(String formId, String mappingId, Actor actor) {
        JsonNode catalog = catalog(false);
        Match match = find(catalog, formId, new ArrayList<>());
        if (match == null || !"form".equals(match.node().path("kind").asText())) throw ApiException.notFound("单据表单不存在");
        if (mapper.deleteAccountMapping(formId, mappingId) == 0) throw ApiException.notFound("科目映射不存在");
    }

    /** 将接口收到的树拆成节点行、事前审批关联行和科目映射行后整体保存。 */
    private void saveCatalogRows(JsonNode catalog) {
        Map<String, Long[]> existingPointers = new HashMap<>();
        for (Map<String, Object> row : mapper.selectCatalogNodes()) {
            existingPointers.put(string(row, "node_id"),
                    new Long[]{longValue(row.get("form_config_id")), longValue(row.get("flow_config_id"))});
        }
        // 关联表对 preapproval_node_id 也有外键，必须先清关联再删节点。
        mapper.deletePreapprovalForms();
        mapper.deleteCatalogNodes();
        List<PreapprovalLink> preapprovalLinks = new ArrayList<>();
        if (catalog != null && catalog.isArray()) {
            for (JsonNode node : catalog) insertNode(node, null, 0, existingPointers, preapprovalLinks);
        }
        // 整棵树的所有节点插入完成后再写关联表，避免目标事前审批节点尚未存在时触发外键失败。
        for (PreapprovalLink link : preapprovalLinks) {
            mapper.insertNodePreapprovalForm(link.nodeId(), link.preapprovalNodeId(), link.sortOrder());
        }
        mapper.markCatalogNormalized();
    }

    private void insertNode(JsonNode source, String parentId, int order, Map<String, Long[]> existingPointers,
                            List<PreapprovalLink> preapprovalLinks) {
        String id = jsons.text(source, "id", null);
        if (id == null) throw ApiException.badRequest("菜单或表单节点缺少 id");
        JsonNode other = source.path("other");
        Long[] existing = existingPointers.getOrDefault(id, new Long[]{null, null});
        boolean ownForm = source.path("ownForm").asBoolean(true);
        boolean ownFlow = source.path("ownFlow").asBoolean(true);
        // 发布接口已经更新了数据库中的生效版本指针，目录保存优先保留数据库指针，
        // 避免设计器保存后前端仍带着旧目录快照把指针覆盖回旧版本。
        Long formConfigId = ownForm
                ? (existing[0] != null ? existing[0] : nullableLong(source.path("formConfigId")))
                : null;
        Long flowConfigId = ownFlow
                ? (existing[1] != null ? existing[1] : nullableLong(source.path("flowConfigId")))
                : null;

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("nodeId", id);
        row.put("parentNodeId", parentId);
        row.put("nodeName", jsons.text(source, "name", id));
        row.put("nodeKind", "form".equals(source.path("kind").asText()) ? "FORM" : "FOLDER");
        row.put("documentFamily", jsons.text(source, "family", null));
        row.put("formConfigId", formConfigId);
        row.put("flowConfigId", flowConfigId);
        row.put("sortOrder", order);
        row.put("enabled", source.path("enabled").asBoolean(true) ? 1 : 0);
        row.put("publishStatus", jsons.text(source, "status", null));
        row.put("ownForm", ownForm ? 1 : 0);
        row.put("ownFlow", ownFlow ? 1 : 0);
        row.put("needInvoice", other.path("needInvoice").asBoolean(false) ? 1 : 0);
        row.put("needPaymentDetail", other.path("needDetail").asBoolean(false) ? 1 : 0);
        row.put("needApplicationContent", other.path("needApplicationContent").asBoolean(true) ? 1 : 0);
        row.put("requirePreapproval", other.path("requirePreapproval").asBoolean(false) ? 1 : 0);
        row.put("projectBudgetControl", other.path("projectBudgetControl").asBoolean(false) ? 1 : 0);
        mapper.insertCatalogNode(row);

        JsonNode preapprovalIds = other.path("preapprovalFormIds");
        if (!preapprovalIds.isArray()) preapprovalIds = source.path("preapprovalFormIds");
        for (int i = 0; preapprovalIds.isArray() && i < preapprovalIds.size(); i++) {
            String formId = preapprovalIds.get(i).asText("");
            if (!formId.isBlank()) preapprovalLinks.add(new PreapprovalLink(id, formId, i));
        }

        if ("FORM".equals(row.get("nodeKind"))) {
            JsonNode mappings = source.path("accountMappings");
            for (int i = 0; mappings.isArray() && i < mappings.size(); i++) {
                mapper.insertAccountMapping(mappingRow(mappings.get(i), id, i));
            }
        }
        JsonNode children = source.path("children");
        for (int i = 0; children.isArray() && i < children.size(); i++) {
            insertNode(children.get(i), id, i, existingPointers, preapprovalLinks);
        }
    }

    private record PreapprovalLink(String nodeId, String preapprovalNodeId, int sortOrder) { }

    private Map<String, Object> mappingRow(JsonNode source, String formId, int order) {
        JsonNode auxiliary = source.path("auxiliaryAccounting").isArray()
                ? source.path("auxiliaryAccounting") : source.path("auxiliary");
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("mappingId", jsons.text(source, "id", java.util.UUID.randomUUID().toString()));
        row.put("formNodeId", formId);
        row.put("accountSetCode", jsons.text(source, "accountSetCode", null));
        row.put("departmentFeeCategory", jsons.text(source, "departmentFeeCategory", ""));
        row.put("subjectCode", jsons.text(source, "subjectCode", ""));
        row.put("subjectName", jsons.text(source, "subjectName", ""));
        row.put("auxiliaryPerson", hasAux(auxiliary, "员工") || hasAux(auxiliary, "个人") ? 1 : 0);
        row.put("auxiliaryDepartment", hasAux(auxiliary, "部门") ? 1 : 0);
        row.put("auxiliaryProject", hasAux(auxiliary, "项目") ? 1 : 0);
        row.put("auxiliarySupplier", hasAux(auxiliary, "供应商") ? 1 : 0);
        row.put("auxiliaryContract", hasAux(auxiliary, "合同") ? 1 : 0);
        row.put("auxiliaryBankCard", hasAux(auxiliary, "银行账号") || hasAux(auxiliary, "银行卡") ? 1 : 0);
        row.put("auxiliaryBusinessPerson", hasAux(auxiliary, "业务员") ? 1 : 0);
        row.put("sortOrder", order);
        return row;
    }

    private boolean hasAux(JsonNode values, String expected) {
        if (!values.isArray()) return false;
        for (JsonNode value : values) if (expected.equals(value.asText())) return true;
        return false;
    }

    private JsonNode buildCatalog(List<Map<String, Object>> nodes, List<Map<String, Object>> mappings,
                                  List<Map<String, Object>> preapprovalForms) {
        Map<String, ObjectNode> byId = new LinkedHashMap<>();
        Map<String, ArrayNode> mappingsByNode = new LinkedHashMap<>();
        Map<String, ArrayNode> preapprovalByNode = new LinkedHashMap<>();

        for (Map<String, Object> row : mappings) {
            ObjectNode item = jsons.mapper().createObjectNode();
            item.put("id", value(row, "mapping_id"));
            item.put("accountSetCode", value(row, "account_set_code"));
            item.put("departmentFeeCategory", value(row, "department_fee_category"));
            item.put("subjectCode", value(row, "subject_code"));
            item.put("subjectName", value(row, "subject_name"));
            ArrayNode auxiliary = item.putArray("auxiliaryAccounting");
            addAux(auxiliary, row, "auxiliary_supplier", "供应商");
            addAux(auxiliary, row, "auxiliary_department", "部门");
            addAux(auxiliary, row, "auxiliary_person", "员工");
            addAux(auxiliary, row, "auxiliary_project", "项目");
            addAux(auxiliary, row, "auxiliary_bank_card", "银行账号");
            addAux(auxiliary, row, "auxiliary_business_person", "业务员");
            mappingsByNode.computeIfAbsent(value(row, "form_node_id"), ignored -> jsons.mapper().createArrayNode()).add(item);
        }
        for (Map<String, Object> row : preapprovalForms) {
            Object nodeId = row.get("nodeId");
            Object formId = row.get("preapprovalNodeId");
            if (nodeId == null || formId == null) continue;
            preapprovalByNode.computeIfAbsent(nodeId.toString(), ignored -> jsons.mapper().createArrayNode()).add(formId.toString());
        }

        for (Map<String, Object> row : nodes) {
            ObjectNode node = jsons.mapper().createObjectNode();
            String id = value(row, "node_id");
            String kind = "FORM".equals(value(row, "node_kind")) ? "form" : "folder";
            node.put("id", id);
            node.put("name", value(row, "node_name"));
            node.put("kind", kind);
            node.put("enabled", bool(row.get("enabled")));
            node.put("ownForm", bool(row.get("own_form")));
            node.put("ownFlow", bool(row.get("own_flow")));
            String family = value(row, "document_family");
            if (family != null) node.put("family", family);
            String status = value(row, "publish_status");
            if (status != null) node.put("status", status);
            Long formConfigId = longValue(row.get("form_config_id"));
            Long flowConfigId = longValue(row.get("flow_config_id"));
            if (formConfigId != null) node.put("formConfigId", formConfigId);
            if (flowConfigId != null) node.put("flowConfigId", flowConfigId);
            if ("form".equals(kind)) {
                node.put("formId", id);
                ObjectNode other = node.putObject("other");
                other.put("needInvoice", bool(row.get("need_invoice")));
                other.put("needDetail", bool(row.get("need_payment_detail")));
                other.put("needApplicationContent", bool(row.get("need_application_content")));
                other.put("requirePreapproval", bool(row.get("require_preapproval")));
                other.put("projectBudgetControl", bool(row.get("project_budget_control")));
                ArrayNode allowed = preapprovalByNode.getOrDefault(id, jsons.mapper().createArrayNode());
                other.set("preapprovalFormIds", allowed);
                ArrayNode nodeMappings = mappingsByNode.getOrDefault(id, jsons.mapper().createArrayNode());
                for (JsonNode mapping : nodeMappings) ((ObjectNode) mapping).put("feeType", node.path("name").asText());
                node.set("accountMappings", nodeMappings);
            } else node.putArray("children");
            byId.put(id, node);
        }

        ArrayNode roots = jsons.mapper().createArrayNode();
        for (Map<String, Object> row : nodes) {
            ObjectNode node = byId.get(value(row, "node_id"));
            String parent = value(row, "parent_node_id");
            if (parent == null || !byId.containsKey(parent)) roots.add(node);
            else byId.get(parent).withArray("children").add(node);
        }
        return roots;
    }

    private void addAux(ArrayNode output, Map<String, Object> row, String key, String label) {
        if (bool(row.get(key))) output.add(label);
    }

    /** 表单读取：先读关系表，再兼容旧 JSON 默认值。 */
    @Override
    public JsonNode form(String key, Long version) {
        String resolved = resolveConfigKey(key, "form");
        if (version != null) {
            JsonNode typed = formByVersionId(version);
            if (typed != null) return typed;
            if (version == 1L) {
                JsonNode system = formBySystem(key, resolved, familyOf(key));
                if (system != null) return system;
                try {
                    return defaultFormForNode(resolved, familyOf(key));
                } catch (ApiException ignored) {
                    // 下面继续尝试旧 JSON 版本快照。
                }
            }
            JsonNode legacy = legacyVersion("form", resolved, version);
            if (legacy != null) return legacy;
            throw ApiException.notFound("指定的表单版本不存在");
        }

        Long active = activeVersionId(key, "form");
        JsonNode typed = active == null ? null : formByVersionId(active);
        if (typed != null) return typed;
        JsonNode system = formBySystem(key, resolved, familyOf(key));
        if (system != null) return system;
        return defaultFormForNode(resolved, familyOf(key));
    }

    @Override
    public JsonNode flow(String key) {
        String resolved = resolveConfigKey(key, "flow");
        Long active = activeVersionId(key, "flow");
        JsonNode typed = active == null ? null : flowByVersionId(active);
        if (typed != null) return typed;
        JsonNode system = flowBySystem(key, resolved, familyOf(key));
        if (system != null) return system;
        return defaultFlow(key, resolved);
    }

    @Override
    public JsonNode ownForm(String key) {
        return form(key, null);
    }

    @Override
    public JsonNode ownFlow(String key) {
        return flow(key);
    }

    /** 发布新版本：关系表为主，旧 JSON 作为迁移期快照保留。 */
    @Override
    @Transactional
    public long publish(String kind, String key, JsonNode value, Actor actor) {
        String normalizedKind = "flow".equals(kind) ? "flow" : "form";
        JsonNode config = jsons.object(value);
        Long versionId = insertVersion(normalizedKind, key, config, false, actor.id());
        if ("flow".equals(normalizedKind)) versionWriter.writeFlow(versionId, config, actor.organizationId());
        else versionWriter.writeForm(versionId, config);
        if ("flow".equals(normalizedKind)) mapper.updateNodeFlowConfigId(key, versionId);
        else mapper.updateNodeFormConfigId(key, versionId);
        return versionId;
    }

    @Override
    public JsonNode latest(String kind, String key) {
        return "flow".equals(kind) ? flow(key) : form(key, null);
    }

    @Override
    public JsonNode byVersion(String kind, String key, Long version) {
        JsonNode typed = "flow".equals(kind) ? flowByVersionId(version) : formByVersionId(version);
        if (typed != null) return typed;
        return legacyVersion(kind, resolveConfigKey(key, kind), version);
    }

    private Long insertVersion(String kind, String key, JsonNode value, boolean system, String actor) {
        Integer nextVersion = mapper.nextVersion(kind, key);
        int versionNo = nextVersion == null ? 1 : nextVersion;
        String json = jsons.write(value);
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("configKind", kind);
        row.put("configKey", key);
        row.put("versionNo", versionNo);
        row.put("configJson", json);
        row.put("versionStatus", "PUBLISHED");
        row.put("isSystem", system ? 1 : 0);
        row.put("publishedAt", LocalDateTime.now());
        row.put("publishedBy", actor == null ? "system" : actor);
        row.put("legacyJson", json);
        row.put("createdBy", actor == null ? "system" : actor);
        mapper.insertVersionHeader(row);
        Long versionId = longValue(row.get("versionId"));
        if (versionId == null) throw new IllegalStateException("配置版本号生成失败");
        return versionId;
    }

    /** 把关系表还原成设计器使用的表单 JSON。 */
    private JsonNode formByVersionId(Long versionId) {
        Map<String, Object> header = mapper.selectVersionHeader(versionId);
        if (header == null) return null;
        String kind = string(header, "configKind");
        if (!"form".equals(kind) && !"folder-form".equals(kind)) return null;

        List<Map<String, Object>> groups = mapper.selectFormGroups(versionId);
        List<Map<String, Object>> fields = mapper.selectFormFields(versionId);
        if (groups.isEmpty() && fields.isEmpty()) return legacyVersion(kind, string(header, "configKey"), versionId);

        Map<Long, ArrayNode> optionsByField = new HashMap<>();
        for (Map<String, Object> option : mapper.selectFormFieldOptions(versionId)) {
            String optionValue = value(option, "optionValue");
            String optionLabel = value(option, "optionLabel");
            // 设计器把简单静态选项当作字符串编辑；只有值/显示名不同时才返回对象。
            JsonNode item = optionValue != null && optionValue.equals(optionLabel)
                    ? jsons.mapper().getNodeFactory().textNode(optionValue)
                    : jsons.mapper().createObjectNode().put("value", optionValue).put("label", optionLabel);
            optionsByField.computeIfAbsent(longValue(option.get("formFieldId")), ignored -> jsons.mapper().createArrayNode()).add(item);
        }
        Map<Long, ArrayNode> columnsByField = new HashMap<>();
        for (Map<String, Object> column : mapper.selectFormFieldColumns(versionId)) {
            ObjectNode item = jsons.mapper().createObjectNode();
            item.put("key", value(column, "columnKey"));
            item.put("label", value(column, "columnLabel"));
            String type = value(column, "columnType");
            if (type != null) item.put("type", type);
            columnsByField.computeIfAbsent(longValue(column.get("formFieldId")), ignored -> jsons.mapper().createArrayNode()).add(item);
        }

        Map<Long, ArrayNode> groupFields = new HashMap<>();
        ArrayNode ungrouped = jsons.mapper().createArrayNode();
        for (Map<String, Object> field : fields) {
            ObjectNode item = fieldNode(field, optionsByField, columnsByField);
            Long groupId = longValue(field.get("formGroupId"));
            if (groupId == null) ungrouped.add(item);
            else groupFields.computeIfAbsent(groupId, ignored -> jsons.mapper().createArrayNode()).add(item);
        }

        ObjectNode form = jsons.mapper().createObjectNode();
        form.put("formVersionId", versionId);
        ArrayNode groupArray = form.putArray("groups");
        for (Map<String, Object> group : groups) {
            ObjectNode item = groupArray.addObject();
            item.put("id", value(group, "groupKey"));
            item.put("name", value(group, "groupName"));
            item.set("fields", groupFields.getOrDefault(longValue(group.get("formGroupId")), jsons.mapper().createArrayNode()));
        }
        // 与原 normalizeForm 行为一致：未分组字段在前，分组字段按分组顺序追加。
        ArrayNode schemaFields = jsons.mapper().createArrayNode();
        ungrouped.forEach(schemaFields::add);
        for (Map<String, Object> group : groups) {
            ArrayNode groupFieldArray = groupFields.get(longValue(group.get("formGroupId")));
            if (groupFieldArray != null) groupFieldArray.forEach(schemaFields::add);
        }
        ObjectNode schema = form.putObject("schema");
        schema.set("fields", schemaFields);
        Map<String, Object> setting = mapper.selectFormSetting(versionId);
        if (setting != null) {
            ObjectNode rules = form.putObject("rules");
            BigDecimal amountMin = decimalValue(setting.get("amountMin"));
            BigDecimal amountMax = decimalValue(setting.get("amountMax"));
            if (amountMin != null) rules.put("amountMin", amountMin);
            if (amountMax != null) rules.put("amountMax", amountMax);
            if (bool(setting.get("amountAllowNegative"))) rules.put("amountAllowNegative", true);
        }
        return form;
    }

    private ObjectNode fieldNode(Map<String, Object> field, Map<Long, ArrayNode> optionsByField,
                                 Map<Long, ArrayNode> columnsByField) {
        ObjectNode item = jsons.mapper().createObjectNode();
        Long fieldId = longValue(field.get("formFieldId"));
        item.put("key", value(field, "fieldKey"));
        item.put("label", value(field, "fieldLabel"));
        item.put("type", value(field, "componentType"));
        String valueType = value(field, "valueType");
        if (valueType != null) item.put("valueType", valueType);
        item.put("required", bool(field.get("isRequired")));
        item.put("width", number(field.get("gridWidth"), 12));
        String placeholder = value(field, "placeholder");
        if (placeholder != null) item.put("placeholder", placeholder);
        String dataSource = value(field, "dataSource");
        if (dataSource != null) item.put("dataSource", dataSource);
        String dictionary = value(field, "dictionaryKey");
        if (dictionary != null) item.put("dictionary", dictionary);
        if (bool(field.get("showWhenLinked"))) item.put("showWhenLinked", true);
        Object maxLength = field.get("maxLength");
        if (maxLength instanceof Number number) item.put("maxLength", number.intValue());
        BigDecimal minValue = decimalValue(field.get("minValue"));
        if (minValue != null) item.put("minValue", minValue);
        BigDecimal maxValue = decimalValue(field.get("maxValue"));
        if (maxValue != null) item.put("maxValue", maxValue);
        String defaultValue = value(field, "defaultValue");
        if (defaultValue != null) item.put("defaultValue", defaultValue);
        ArrayNode options = optionsByField.get(fieldId);
        if (options != null && !options.isEmpty()) item.set("options", options);
        ArrayNode columns = columnsByField.get(fieldId);
        if (columns != null && !columns.isEmpty()) item.set("columns", columns);
        return item;
    }

    /** 把关系表还原成设计器使用的流程 JSON。 */
    private JsonNode flowByVersionId(Long versionId) {
        Map<String, Object> header = mapper.selectVersionHeader(versionId);
        if (header == null || !"flow".equals(string(header, "configKind"))) return null;
        List<Map<String, Object>> nodes = mapper.selectFlowNodes(versionId);
        if (nodes.isEmpty()) return legacyVersion("flow", string(header, "configKey"), versionId);

        Map<Long, List<Map<String, Object>>> rolesByNode = new HashMap<>();
        for (Map<String, Object> role : mapper.selectFlowNodeRoles(versionId)) {
            rolesByNode.computeIfAbsent(longValue(role.get("flowNodeId")), ignored -> new ArrayList<>()).add(role);
        }
        Map<Long, List<Map<String, Object>>> conditionsByNode = new HashMap<>();
        for (Map<String, Object> condition : mapper.selectFlowConditions(versionId)) {
            conditionsByNode.computeIfAbsent(longValue(condition.get("flowNodeId")), ignored -> new ArrayList<>()).add(condition);
        }

        ObjectNode flow = jsons.mapper().createObjectNode();
        flow.put("id", string(header, "configKey"));
        flow.put("flowVersionId", versionId);
        ArrayNode nodeArray = flow.putArray("nodes");
        for (Map<String, Object> node : nodes) {
            Long nodeId = longValue(node.get("flowNodeId"));
            String type = ConfigCodes.nodeTypeLabel(value(node, "nodeType"));
            ObjectNode item = nodeArray.addObject();
            item.put("id", value(node, "nodeKey"));
            item.put("name", value(node, "nodeName"));
            item.put("type", type);
            List<Map<String, Object>> roles = rolesByNode.getOrDefault(nodeId, List.of());
            if ("approver".equals(type)) {
                Map<String, Object> role = firstRole(roles, "APPROVER");
                if (role != null) item.put("role", value(role, "roleNameSnapshot"));
            } else if ("sign".equals(type)) {
                ArrayNode roleArray = item.putArray("roles");
                for (Map<String, Object> role : roles) {
                    if ("SIGN".equals(value(role, "assignmentType"))) roleArray.add(value(role, "roleNameSnapshot"));
                }
                item.put("rule", value(node, "signRule") == null ? "all" : value(node, "signRule"));
            } else if ("condition".equals(type)) {
                item.put("logic", value(node, "conditionLogic") == null ? "AND" : value(node, "conditionLogic"));
                String yesRoute = value(node, "yesRouteLabel");
                String noRoute = value(node, "noRouteLabel");
                if (yesRoute != null) item.put("yesRoute", yesRoute);
                if (noRoute != null) item.put("noRoute", noRoute);
                Map<String, Object> yes = firstRole(roles, "YES");
                Map<String, Object> no = firstRole(roles, "NO");
                if (yes != null) item.put("yesRole", value(yes, "roleNameSnapshot"));
                if (no != null) item.put("noRole", value(no, "roleNameSnapshot"));
                ArrayNode conditionArray = item.putArray("conditions");
                for (Map<String, Object> condition : conditionsByNode.getOrDefault(nodeId, List.of())) {
                    ObjectNode conditionItem = conditionArray.addObject();
                    conditionItem.put("field", ConfigCodes.fieldLabel(value(condition, "fieldCode"), value(condition, "fieldLabelSnapshot")));
                    conditionItem.put("operator", ConfigCodes.operatorLabel(value(condition, "operatorCode")));
                    conditionItem.put("value", value(condition, "compareValue"));
                }
            }
        }
        return flow;
    }

    private Map<String, Object> firstRole(List<Map<String, Object>> roles, String assignmentType) {
        for (Map<String, Object> role : roles) {
            if (assignmentType.equals(value(role, "assignmentType"))) return role;
        }
        return null;
    }

    private Map<String, Object> systemFormVersion(String key, String family) {
        Map<String, Object> header = mapper.selectSystemVersion("form", key);
        if (header == null && family != null) header = mapper.selectSystemVersion("form", family);
        if (header == null) header = mapper.selectSystemVersion("folder-form", key);
        if (header == null && family != null) header = mapper.selectSystemVersion("folder-form", family);
        if (header == null) header = mapper.selectSystemVersion("folder-form", "default");
        return header;
    }

    private JsonNode formBySystem(String key, String resolved, String family) {
        Map<String, Object> header = systemFormVersion(resolved, family);
        if (header == null) header = systemFormVersion(key, family);
        return header == null ? null : formByVersionId(longValue(header.get("versionId")));
    }

    private JsonNode flowBySystem(String key, String resolved, String family) {
        Map<String, Object> header = mapper.selectSystemVersion("flow", resolved);
        if (header == null) header = mapper.selectSystemVersion("flow", key);
        if (header == null && family != null) header = mapper.selectSystemVersion("flow", family);
        return header == null ? null : flowByVersionId(longValue(header.get("versionId")));
    }

    private JsonNode legacyVersion(String kind, String key, Long version) {
        List<String> values = mapper.version(kind, version);
        if (values.isEmpty()) return null;
        JsonNode value = jsons.parse(values.get(0));
        if (!value.isObject()) return null;
        ObjectNode object = jsons.object(value);
        object.put("flow".equals(kind) ? "flowVersionId" : "formVersionId", version);
        return object;
    }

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
        JsonNode root = match.ancestors().get(0);
        return jsons.text(root, "formId", root.path("id").asText(requested));
    }

    private boolean inheritsFromParent(Match match, String kind) {
        if (match == null || match.ancestors().size() <= 1) return false;
        String ownField = "form".equals(kind) ? "ownForm" : "ownFlow";
        if (match.node().hasNonNull(ownField)) return !match.node().path(ownField).asBoolean(false);
        return false;
    }

    private long activeVersionId(String requested, String kind) {
        Match match = find(catalog(true), requested, new ArrayList<>());
        String versionField = "form".equals(kind) ? "formConfigId" : "flowConfigId";
        String ownField = "form".equals(kind) ? "ownForm" : "ownFlow";
        if (match != null) {
            boolean ownsConfig = match.node().path(ownField).asBoolean(true);
            if (ownsConfig) {
                // 使用独立配置时只认本节点指针；指针为空也不能误用父节点。
                if (match.node().hasNonNull(versionField)) return match.node().path(versionField).asLong();
            } else {
                for (int i = match.ancestors().size() - 2; i >= 0; i--) {
                    JsonNode ancestor = match.ancestors().get(i);
                    if (ancestor.path(ownField).asBoolean(true) && ancestor.hasNonNull(versionField)) {
                        return ancestor.path(versionField).asLong();
                    }
                }
            }
        }
        String configKey = resolveConfigKey(requested, kind);
        Map<String, Object> system = mapper.selectSystemVersion(kind, configKey);
        if (system == null) system = mapper.selectSystemVersion("form".equals(kind) ? "folder-form" : "flow", familyOf(requested));
        return system == null ? 1L : longValue(system.get("versionId"));
    }

    @Override
    public List<JsonNode> templates() {
        List<Map<String, Object>> headers = mapper.selectFormTemplates();
        if (headers.isEmpty()) {
            // 用户主动清空模板后不能重新回退到标准默认值。
            Integer saved = mapper.templateStateExists();
            if (saved != null && saved > 0) return List.of();
            List<String> defaults = mapper.defaultTemplates();
            if (defaults.isEmpty()) return List.of();
            return defaults.stream().map(jsons::parse).toList();
        }
        Map<String, ArrayNode> fieldsByTemplate = new HashMap<>();
        for (Map<String, Object> field : mapper.selectFormTemplateFields()) {
            ObjectNode item = jsons.mapper().createObjectNode();
            item.put("key", value(field, "fieldKey"));
            item.put("label", value(field, "fieldLabel"));
            item.put("type", value(field, "componentType"));
            item.put("required", bool(field.get("isRequired")));
            item.put("width", number(field.get("gridWidth"), 12));
            if (bool(field.get("showWhenLinked"))) item.put("showWhenLinked", true);
            fieldsByTemplate.computeIfAbsent(value(field, "templateId"), ignored -> jsons.mapper().createArrayNode()).add(item);
        }
        List<JsonNode> result = new ArrayList<>();
        for (Map<String, Object> header : headers) {
            ObjectNode item = jsons.mapper().createObjectNode();
            String templateId = value(header, "templateId");
            item.put("id", templateId);
            item.put("name", value(header, "templateName"));
            String formKey = value(header, "formKey");
            if (formKey != null) item.put("formId", formKey);
            item.set("fields", fieldsByTemplate.getOrDefault(templateId, jsons.mapper().createArrayNode()));
            result.add(item);
        }
        return result;
    }

    @Override
    @Transactional
    public void saveTemplates(JsonNode values, Actor actor) {
        mapper.markTemplatesSaved(actor.id());
        mapper.deleteFormTemplates();
        if (values != null && values.isArray()) {
            for (JsonNode value : values) versionWriter.writeTemplate(value, actor.id());
        }
    }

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

    private record Match(JsonNode node, List<JsonNode> ancestors) { }

    private Match find(JsonNode nodes, String id, List<JsonNode> ancestors) {
        if (nodes == null || !nodes.isArray()) return null;
        for (JsonNode node : nodes) {
            List<JsonNode> path = new ArrayList<>(ancestors);
            path.add(node);
            if (id.equals(node.path("id").asText()) || id.equals(node.path("formId").asText())) return new Match(node, path);
            Match child = find(node.path("children"), id, path);
            if (child != null) return child;
        }
        return null;
    }

    private String familyOf(String id) {
        Match match = find(catalog(true), id, new ArrayList<>());
        if (match != null) {
            String family = jsons.text(match.node(), "family", null);
            if (family != null) return family;
            return match.ancestors().get(0).path("id").asText();
        }
        return id;
    }

    private String familyOfNode(Map<String, Object> node, Map<String, Map<String, Object>> byId) {
        String family = string(node, "document_family");
        if (family != null && !family.isBlank()) return family;
        String parent = string(node, "parent_node_id");
        Set<String> seen = new HashSet<>();
        while (parent != null && seen.add(parent)) {
            Map<String, Object> parentNode = byId.get(parent);
            if (parentNode == null) break;
            String parentFamily = string(parentNode, "document_family");
            if (parentFamily != null && !parentFamily.isBlank()) return parentFamily;
            parent = string(parentNode, "parent_node_id");
        }
        return string(node, "node_id");
    }

    private JsonNode defaultCatalog() { return standardDefault("catalog", "default"); }

    private JsonNode defaultFormForNode(String key, String family) {
        Match match = find(catalog(true), key, new ArrayList<>());
        if (match != null && "folder".equals(match.node().path("kind").asText())) return defaultFolderForm(family);
        return defaultForm(key, key, family);
    }

    private JsonNode defaultFolderForm(String family) {
        JsonNode configured = findStandardDefault("folder-form", family);
        if (configured == null) configured = findStandardDefault("folder-form", "default");
        if (configured != null) return configured;
        throw defaultsNotInitialized("folder-form", family);
    }

    private JsonNode defaultForm(String key, String resolved, String family) {
        JsonNode configured = findStandardDefault("form", key);
        if (configured == null) configured = findStandardDefault("form", resolved);
        if (configured == null) configured = findStandardDefault("form", family);
        if (configured != null) return configured;
        throw defaultsNotInitialized("form", key);
    }

    private JsonNode defaultFlow(String key, String resolved) {
        JsonNode configured = findStandardDefault("flow", key);
        if (configured == null) configured = findStandardDefault("flow", resolved);
        if (configured == null) configured = findStandardDefault("flow", familyOf(key));
        if (configured != null) return configured;
        throw defaultsNotInitialized("flow", key);
    }

    private JsonNode standardDefault(String kind, String key) {
        JsonNode value = findStandardDefault(kind, key);
        if (value != null) return value;
        throw defaultsNotInitialized(kind, key);
    }

    private JsonNode findStandardDefault(String kind, String key) {
        if (key == null || key.isBlank()) return null;
        List<String> rows = mapper.standardDefault(kind, key);
        return rows.isEmpty() ? null : jsons.parse(rows.get(0));
    }

    private ApiException defaultsNotInitialized(String kind, String key) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                "数据库未初始化标准配置默认值：" + kind + "/" + key + "，请执行 sql/insert-all-data.sql");
    }

    private String value(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return value == null ? null : value.toString();
    }

    private String string(Map<String, Object> row, String key) { return value(row, key); }

    private Long longValue(Object value) {
        if (value == null) return null;
        if (value instanceof Number number) return number.longValue();
        try { return Long.valueOf(value.toString()); } catch (NumberFormatException ignored) { return null; }
    }

    private boolean bool(Object value) {
        if (value instanceof Boolean b) return b;
        if (value instanceof Number number) return number.intValue() != 0;
        return value != null && ("1".equals(value.toString()) || "true".equalsIgnoreCase(value.toString()));
    }

    private int number(Object value, int fallback) {
        return value instanceof Number n ? n.intValue() : fallback;
    }

    private BigDecimal decimalValue(Object value) {
        if (value == null) return null;
        if (value instanceof BigDecimal decimal) return decimal;
        if (value instanceof Number number) return new BigDecimal(number.toString());
        try { return new BigDecimal(value.toString()); } catch (NumberFormatException ignored) { return null; }
    }

    private Long nullableLong(JsonNode value) {
        if (value == null || value.isNull() || value.asText().isBlank()) return null;
        try { return Long.valueOf(value.asText()); } catch (NumberFormatException ignored) { return null; }
    }
}
