/**
 * 业务服务实现：配置目录、表单、流程和模板的关系化读写。
 *
 * 设计器接口仍返回原有嵌套 JSON，数据库存储已经拆成可查询的业务表；
 * 配置版本只保留元数据，表单和流程内容全部以关系表为准。
 */
package com.crown.expense.service.config.impl;


import com.crown.expense.common.Java8Compat;
import com.crown.expense.common.ApiException;
import com.crown.expense.common.EngineeringSpecialties;
import com.crown.expense.common.Jsons;
import com.crown.expense.dao.config.ConfigMapper;
import com.crown.expense.security.Actor;
import com.crown.expense.service.config.ConfigService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ConfigServiceImpl implements ConfigService {
    private static final Map<String, Integer> CATALOG_ROOT_ORDER = Java8Compat.mapOf(
            "REIMBURSEMENT", 0,
            "PREAPPROVAL", 1,
            "ADVANCE", 2,
            "LOAN", 3
    );
    private final ConfigMapper mapper;
    private final Jsons jsons;
    private final ConfigVersionWriter versionWriter;
    /** 表单/流程版本不可变，按 versionId 缓存还原后的 JSON，避免设计器和单据每次重复查多张明细表。 */
    private final Map<Long, JsonNode> formVersionCache = new ConcurrentHashMap<>();
    private final Map<Long, JsonNode> flowVersionCache = new ConcurrentHashMap<>();

    public ConfigServiceImpl(ConfigMapper mapper, Jsons jsons, ConfigVersionWriter versionWriter) {
        this.mapper = mapper;
        this.jsons = jsons;
        this.versionWriter = versionWriter;
    }

    /** 查询目录树；目录为空说明初始化种子尚未执行。 */
    @Override
    @Transactional
    public JsonNode catalog(boolean active) {
        return buildCatalog(catalogNodes(), mapper.selectAccountMappings(), mapper.selectPreapprovalForms());
    }

    @Override
    public JsonNode applicationCatalog() {
        // 申请单选项需要按科目映射的部门费用分类筛选，这里一并返回映射数据。
        return buildCatalog(catalogNodes(), mapper.selectAccountMappings(), Java8Compat.listOf());
    }

    @Override
    public JsonNode documentOptions(String nodeId, boolean includePreapprovalTypes) {
        Map<String, Object> row = mapper.selectCatalogConfigNode(nodeId);
        if (row == null) return null;
        List<Map<String, Object>> allowed = includePreapprovalTypes && bool(row.get("require_preapproval"))
                ? mapper.selectNodePreapprovalForms(nodeId) : Java8Compat.listOf();
        return buildCatalog(Java8Compat.listOf(row), Java8Compat.listOf(), allowed).get(0).path("other");
    }

    @Override
    @Transactional(readOnly = true)
    public JsonNode applicationForm(String nodeId) {
        Map<String, Object> row = mapper.selectCatalogConfigNode(nodeId);
        if (row == null || !"FORM".equals(value(row, "node_kind")) || !bool(row.get("enabled"))) {
            throw ApiException.notFound("表单不存在或已停用");
        }
        List<Map<String, Object>> allowed = bool(row.get("require_preapproval"))
                ? mapper.selectNodePreapprovalForms(nodeId) : Java8Compat.listOf();
        JsonNode node = buildCatalog(Java8Compat.listOf(row), mapper.selectNodeAccountMappings(nodeId), allowed).get(0);
        ObjectNode result = jsons.mapper().createObjectNode();
        result.set("node", node);
        result.set("form", activeForm(nodeId, nodeConfiguration(nodeId, "form_config_id", row)));
        return result;
    }

    private List<Map<String, Object>> catalogNodes() {
        List<Map<String, Object>> rows = mapper.selectCatalogNodes();
        if (rows.isEmpty()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                    "业务菜单未初始化，请执行 sql/insert-all-data.sql");
        }
        return rows;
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
        if (nodeName == null || Java8Compat.isBlank(nodeName)) throw ApiException.badRequest("名称不能为空");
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
    public JsonNode createAccountMapping(String formId, JsonNode mapping, Actor actor) {
        Map<String, Object> node = mappingNode(formId, mapping);
        String mappingId = jsons.text(mapping, "id", null);
        validateMappingDimension(formId, null, mapping);
        ObjectNode saved = normalizedMapping(mapping, mappingId, string(node, "node_name"));
        mapper.insertAccountMapping(mappingRow(saved, formId, saved.path("sortOrder").asInt(0)));
        return saved;
    }

    @Override
    @Transactional
    public JsonNode updateAccountMapping(String formId, String mappingId, JsonNode mapping, Actor actor) {
        if (mapping == null || !mapping.isObject()) throw ApiException.badRequest("科目映射内容不能为空");
        Map<String, Object> node = mapper.selectAccountMappingContext(formId, mappingId);
        if (node == null || !"FORM".equalsIgnoreCase(string(node, "node_kind")))
            throw ApiException.notFound("单据表单不存在");
        if (node.get("mapping_id") == null)
            throw ApiException.notFound("科目映射不存在");
        validateMappingAuxiliary(mapping, node);
        validateMappingDimension(formId, mappingId, mapping);
        ObjectNode saved = normalizedMapping(mapping, mappingId, string(node, "node_name"));
        mapper.updateAccountMapping(mappingRow(saved, formId, saved.path("sortOrder").asInt(0)));
        return saved;
    }

    private Map<String, Object> mappingNode(String formId, JsonNode mapping) {
        if (mapping == null || !mapping.isObject()) throw ApiException.badRequest("科目映射内容不能为空");
        Map<String, Object> node = mapper.selectCatalogConfigNode(formId);
        if (node == null || !"FORM".equalsIgnoreCase(string(node, "node_kind")))
            throw ApiException.notFound("单据表单不存在");
        validateMappingAuxiliary(mapping, node);
        return node;
    }

    private void validateMappingAuxiliary(JsonNode mapping, Map<String, Object> node) {
        JsonNode auxiliary = mapping.path("auxiliaryAccounting").isArray()
                ? mapping.path("auxiliaryAccounting") : mapping.path("auxiliary");
        if (!bool(node.get("need_payment_detail"))
                && (hasAux(auxiliary, "银行账号") || hasAux(auxiliary, "银行卡"))) {
            throw ApiException.badRequest("请先在单据其他配置中开启关联付款，再勾选银行账号辅助核算");
        }
    }

    private void validateMappingDimension(String formId, String mappingId, JsonNode mapping) {
        String departmentCategory = mapping.path("departmentFeeCategory")
                .asText(mapping.path("departmentCategory").asText("")).trim();
        if (Java8Compat.isBlank(departmentCategory)) throw ApiException.badRequest("请选择部门费用分类");
        for (Map<String, Object> existing : mapper.selectNodeAccountMappings(formId)) {
            if (mappingId != null && mappingId.equals(value(existing, "mapping_id"))) continue;
            if (departmentCategory.equals(value(existing, "department_fee_category"))) {
                throw ApiException.conflict("此单据类型下已存在相同部门费用分类的科目映射");
            }
        }
    }

    private ObjectNode normalizedMapping(JsonNode mapping, String mappingId, String formName) {
        if (mappingId == null || Java8Compat.isBlank(mappingId)) throw ApiException.badRequest("科目映射标识不能为空");
        ObjectNode saved = jsons.object(mapping);
        saved.put("id", mappingId);
        saved.put("feeType", formName);
        return saved;
    }

    @Override
    @Transactional
    public void deleteAccountMapping(String formId, String mappingId, Actor actor) {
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
    }

    private void insertNode(JsonNode source, String parentId, int order, Map<String, Long[]> existingPointers,
                            List<PreapprovalLink> preapprovalLinks) {
        String id = jsons.text(source, "id", null);
        if (id == null) throw ApiException.badRequest("菜单或表单节点缺少 id");
        JsonNode other = source.path("other");
        Long[] existing = existingPointers.getOrDefault(id, new Long[]{null, null});
        // 发布接口已经更新了数据库中的生效版本指针，目录保存优先保留数据库指针，
        // 避免设计器保存后前端仍带着旧目录快照把指针覆盖回旧版本。
        Long formConfigId = existing[0] != null ? existing[0] : nullableLong(source.path("formConfigId"));
        Long flowConfigId = existing[1] != null ? existing[1] : nullableLong(source.path("flowConfigId"));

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
            if (!Java8Compat.isBlank(formId)) preapprovalLinks.add(new PreapprovalLink(id, formId, i));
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

    private static final class PreapprovalLink {
        private final String nodeId;
        private final String preapprovalNodeId;
        private final int sortOrder;

        private PreapprovalLink(String nodeId, String preapprovalNodeId, int sortOrder) {
            this.nodeId = nodeId;
            this.preapprovalNodeId = preapprovalNodeId;
            this.sortOrder = sortOrder;
        }

        private String nodeId() { return nodeId; }

        private String preapprovalNodeId() { return preapprovalNodeId; }

        private int sortOrder() { return sortOrder; }
    }

    private Map<String, Object> mappingRow(JsonNode source, String formId, int order) {
        JsonNode auxiliary = source.path("auxiliaryAccounting").isArray()
                ? source.path("auxiliaryAccounting") : source.path("auxiliary");
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("mappingId", jsons.text(source, "id", java.util.UUID.randomUUID().toString()));
        row.put("formNodeId", formId);
        // 兼容旧版映射表中的账套列；科目映射现在只按部门费用分类配置。
        row.put("accountSetCode", "");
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
            item.put("departmentFeeCategory", value(row, "department_fee_category"));
            item.put("subjectCode", value(row, "subject_code"));
            item.put("subjectName", value(row, "subject_name"));
            item.put("sortOrder", number(row.get("sort_order"), 0));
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

        List<ObjectNode> rootNodes = new ArrayList<>();
        for (Map<String, Object> row : nodes) {
            ObjectNode node = byId.get(value(row, "node_id"));
            String parent = value(row, "parent_node_id");
            if (parent == null || !byId.containsKey(parent)) rootNodes.add(node);
            else byId.get(parent).withArray("children").add(node);
        }
        rootNodes.sort(Comparator.comparingInt(node -> CATALOG_ROOT_ORDER
                .getOrDefault(node.path("id").asText(), Integer.MAX_VALUE)));
        ArrayNode roots = jsons.mapper().createArrayNode();
        roots.addAll(rootNodes);
        return roots;
    }

    private void addAux(ArrayNode output, Map<String, Object> row, String key, String label) {
        if (bool(row.get(key))) output.add(label);
    }

    /** 表单读取：先读当前生效版本，再读系统默认版本。 */
    @Override
    public JsonNode form(String key, Long version) {
        if (version != null) {
            JsonNode typed = formByVersionId(version);
            if (typed != null) return typed;
            if (version == 1L) {
                ConfigResolution resolution = nodeConfiguration(key, "form_config_id", mapper.selectCatalogConfigNode(key));
                JsonNode system = formBySystem(key, resolution.family());
                if (system != null) return system;
                throw defaultsNotInitialized("form", key);
            }
            throw ApiException.notFound("指定的表单版本不存在");
        }

        return activeForm(key, nodeConfiguration(key, "form_config_id", mapper.selectCatalogConfigNode(key)));
    }

    private JsonNode activeForm(String key, ConfigResolution resolution) {
        Long active = resolution.versionId();
        if (active == null) active = mapper.selectLatestPublishedVersionId("form", key);
        JsonNode typed = active == null ? null : formByVersionId(active);
        if (typed != null) return typed;
        JsonNode system = formBySystem(key, resolution.family());
        if (system != null) return system;
        throw defaultsNotInitialized("form", key);
    }

    @Override
    public JsonNode flow(String key) {
        ConfigResolution resolution = nodeConfiguration(key, "flow_config_id", mapper.selectCatalogConfigNode(key));
        Long active = resolution.versionId();
        if (active == null) active = mapper.selectLatestPublishedVersionId("flow", key);
        JsonNode typed = active == null ? null : flowByVersionId(active);
        if (typed != null) return typed;
        JsonNode system = flowBySystem(key, resolution.family());
        if (system != null) return system;
        throw defaultsNotInitialized("flow", key);
    }

    /** 发布新版本：版本头和明细全部写入关系表。 */
    @Override
    @Transactional
    public long publish(String kind, String key, JsonNode value, Actor actor) {
        String normalizedKind = "flow".equals(kind) ? "flow" : "form";
        JsonNode config = jsons.object(value);
        if ("flow".equals(normalizedKind)) validateCashierLastNode(key, config);
        Long versionId = insertVersion(normalizedKind, key, false, actor.id());
        if ("flow".equals(normalizedKind)) versionWriter.writeFlow(versionId, config, actor.organizationId());
        else versionWriter.writeForm(versionId, config);
        if ("flow".equals(normalizedKind)) mapper.updateNodeFlowConfigId(key, versionId);
        else mapper.updateNodeFormConfigId(key, versionId);
        return versionId;
    }

    private void validateCashierLastNode(String key, JsonNode flow) {
        Map<String, Object> catalogNode = mapper.selectCatalogConfigNode(key);
        if (catalogNode == null || !bool(catalogNode.get("need_payment_detail"))) return;
        JsonNode nodes = flow.path("nodes");
        JsonNode lastApprovalNode = null;
        if (nodes.isArray()) {
            for (JsonNode node : nodes) {
                String type = node.path("type").asText("");
                if (!"start".equalsIgnoreCase(type) && !"end".equalsIgnoreCase(type)) lastApprovalNode = node;
            }
        }
        String role = lastApprovalNode == null ? "" : lastApprovalNode.path("role").asText(
                lastApprovalNode.path("roleKey").asText(""));
        boolean cashier = lastApprovalNode != null && "approver".equalsIgnoreCase(lastApprovalNode.path("type").asText())
                && ("出纳".equals(role) || "role-cashier".equals(role) || "CASHIER".equalsIgnoreCase(role));
        if (!cashier) throw ApiException.badRequest("已开启关联付款，审批流最后一个节点必须是“出纳”审批人节点");
    }

    @Override
    public JsonNode latest(String kind, String key) {
        return "flow".equals(kind) ? flow(key) : form(key, null);
    }

    @Override
    public JsonNode byVersion(String kind, String key, Long version) {
        JsonNode typed = "flow".equals(kind) ? flowByVersionId(version) : formByVersionId(version);
        if (typed != null) return typed;
        throw ApiException.notFound("指定的配置版本不存在");
    }

    private Long insertVersion(String kind, String key, boolean system, String actor) {
        Integer nextVersion = mapper.nextVersion(kind, key);
        int versionNo = nextVersion == null ? 1 : nextVersion;
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("configKind", kind);
        row.put("configKey", key);
        row.put("versionNo", versionNo);
        row.put("versionStatus", "PUBLISHED");
        row.put("isSystem", system ? 1 : 0);
        row.put("publishedAt", LocalDateTime.now());
        row.put("publishedBy", actor == null ? "system" : actor);
        row.put("createdBy", actor == null ? "system" : actor);
        mapper.insertVersionHeader(row);
        Long versionId = longValue(row.get("versionId"));
        if (versionId == null) throw new IllegalStateException("配置版本号生成失败");
        return versionId;
    }

    /** 把关系表还原成设计器使用的表单 JSON。 */
    private JsonNode formByVersionId(Long versionId) {
        JsonNode cached = versionId == null ? null : formVersionCache.get(versionId);
        if (cached != null) return cached.deepCopy();
        Map<String, Object> header = mapper.selectVersionHeader(versionId);
        if (header == null) return null;
        String kind = string(header, "configKind");
        if (!"form".equals(kind) && !"folder-form".equals(kind)) return null;

        List<Map<String, Object>> groups = mapper.selectFormGroups(versionId);
        List<Map<String, Object>> fields = mapper.selectFormFields(versionId);
        if (groups.isEmpty() && fields.isEmpty()) return null;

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
        Map<Long, ArrayNode> groupFields = new HashMap<>();
        ArrayNode ungrouped = jsons.mapper().createArrayNode();
        for (Map<String, Object> field : fields) {
            ObjectNode item = fieldNode(field, optionsByField);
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
        if (EngineeringSpecialties.FORM_ID.equals(value(header, "configKey"))) {
            EngineeringSpecialties.orderGroups(groupArray);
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
        if (versionId != null) formVersionCache.put(versionId, form);
        return form.deepCopy();
    }

    private ObjectNode fieldNode(Map<String, Object> field, Map<Long, ArrayNode> optionsByField) {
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
        if (maxLength instanceof Number) item.put("maxLength", ((Number) maxLength).intValue());
        BigDecimal minValue = decimalValue(field.get("minValue"));
        if (minValue != null) item.put("minValue", minValue);
        BigDecimal maxValue = decimalValue(field.get("maxValue"));
        if (maxValue != null) item.put("maxValue", maxValue);
        String defaultValue = value(field, "defaultValue");
        if (defaultValue != null) item.put("defaultValue", defaultValue);
        ArrayNode options = optionsByField.get(fieldId);
        if (options != null && !options.isEmpty()) item.set("options", options);
        return item;
    }

    /** 把关系表还原成设计器使用的流程 JSON。 */
    private JsonNode flowByVersionId(Long versionId) {
        JsonNode cached = versionId == null ? null : flowVersionCache.get(versionId);
        if (cached != null) return cached.deepCopy();
        Map<String, Object> header = mapper.selectVersionHeader(versionId);
        if (header == null || !"flow".equals(string(header, "configKind"))) return null;
        List<Map<String, Object>> nodes = mapper.selectFlowNodes(versionId);
        if (nodes.isEmpty()) return null;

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
            List<Map<String, Object>> roles = rolesByNode.getOrDefault(nodeId, Java8Compat.listOf());
            if ("approver".equals(type)) {
                Map<String, Object> role = firstRole(roles, "APPROVER");
                if (role != null) {
                    item.put("role", value(role, "roleNameSnapshot"));
                    item.put("roleKey", value(role, "roleKey"));
                }
            } else if ("sign".equals(type)) {
                ArrayNode roleArray = item.putArray("roles");
                ArrayNode roleKeyArray = item.putArray("roleKeys");
                for (Map<String, Object> role : roles) {
                    if ("SIGN".equals(value(role, "assignmentType"))) {
                        roleArray.add(value(role, "roleNameSnapshot"));
                        roleKeyArray.add(value(role, "roleKey"));
                    }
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
                if (yes != null) {
                    item.put("yesRole", value(yes, "roleNameSnapshot"));
                    item.put("yesRoleKey", value(yes, "roleKey"));
                }
                if (no != null) {
                    item.put("noRole", value(no, "roleNameSnapshot"));
                    item.put("noRoleKey", value(no, "roleKey"));
                }
                ArrayNode conditionArray = item.putArray("conditions");
                for (Map<String, Object> condition : conditionsByNode.getOrDefault(nodeId, Java8Compat.listOf())) {
                    ObjectNode conditionItem = conditionArray.addObject();
                    conditionItem.put("field", ConfigCodes.fieldLabel(value(condition, "fieldCode"), value(condition, "fieldLabelSnapshot")));
                    conditionItem.put("operator", ConfigCodes.operatorLabel(value(condition, "operatorCode")));
                    conditionItem.put("value", value(condition, "compareValue"));
                }
            }
        }
        if (versionId != null) flowVersionCache.put(versionId, flow);
        return flow.deepCopy();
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

    private JsonNode formBySystem(String key, String family) {
        Map<String, Object> header = systemFormVersion(key, family);
        return header == null ? null : formByVersionId(longValue(header.get("versionId")));
    }

    private JsonNode flowBySystem(String key, String family) {
        Map<String, Object> header = mapper.selectSystemVersion("flow", key);
        if (header == null && family != null) header = mapper.selectSystemVersion("flow", family);
        return header == null ? null : flowByVersionId(longValue(header.get("versionId")));
    }

    private ConfigResolution nodeConfiguration(String key, String versionColumn, Map<String, Object> node) {
        if (node == null) return new ConfigResolution(null, key);
        String family = string(node, "document_family");
        return new ConfigResolution(longValue(node.get(versionColumn)), family == null || Java8Compat.isBlank(family) ? key : family);
    }

    @Override
    public List<JsonNode> templates() {
        List<Map<String, Object>> headers = mapper.selectFormTemplates();
        if (headers.isEmpty()) return Java8Compat.listOf();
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
            String formKey = value(header, "formKey");
            String name = value(header, "templateName");
            item.put("name", EngineeringSpecialties.FORM_ID.equals(formKey) ? EngineeringSpecialties.title(templateId, name) : name);
            if (formKey != null) item.put("formId", formKey);
            item.set("fields", fieldsByTemplate.getOrDefault(templateId, jsons.mapper().createArrayNode()));
            result.add(item);
        }
        return result;
    }

    @Override
    @Transactional
    public void saveTemplates(JsonNode values, Actor actor) {
        mapper.deleteFormTemplates();
        if (values != null && values.isArray()) {
            for (int index = 0; index < values.size(); index++) {
                versionWriter.writeTemplate(values.get(index), actor.id(), index);
            }
        }
    }

    @Override
    public JsonNode ledgerSubjects() {
        List<Map<String, Object>> rows = mapper.ledgerSubjects();
        ArrayNode result = jsons.mapper().createArrayNode();
        for (Map<String, Object> row : rows) {
            String code = String.valueOf(row.get("code"));
            String subjectFullName = value(row, "subjectFullName");
            String name = subjectFullName == null || Java8Compat.isBlank(subjectFullName)
                    ? String.valueOf(row.get("name")) : subjectFullName;
            ObjectNode subject = result.addObject();
            subject.put("code", code);
            subject.put("name", name);
            subject.put("availableAuxiliaryAccounting", String.valueOf(row.get("availableAuxiliaryAccounting")));
            subject.put("balanceDirection", String.valueOf(row.get("balanceDirection")));
            subject.put("subjectAttributeName", String.valueOf(row.get("subjectAttributeName")));
            subject.put("subjectLevel", String.valueOf(row.get("subjectLevel")));
            subject.put("parentSubjectCode", String.valueOf(row.get("parentSubjectCode")));
            subject.put("parentSubjectName", String.valueOf(row.get("parentSubjectName")));
            subject.put("level1SubjectName", String.valueOf(row.get("level1SubjectName")));
            subject.put("level2SubjectName", String.valueOf(row.get("level2SubjectName")));
            subject.put("level3SubjectName", String.valueOf(row.get("level3SubjectName")));
            subject.put("remark", String.valueOf(row.get("remark")));
            subject.put("subjectFullName", subjectFullName == null ? "" : subjectFullName);
        }
        return result;
    }

    private static final class Match {
        private final JsonNode node;
        private final List<JsonNode> ancestors;

        private Match(JsonNode node, List<JsonNode> ancestors) {
            this.node = node;
            this.ancestors = ancestors;
        }

        private JsonNode node() { return node; }

        private List<JsonNode> ancestors() { return ancestors; }
    }

    private static final class ConfigResolution {
        private final Long versionId;
        private final String family;

        private ConfigResolution(Long versionId, String family) {
            this.versionId = versionId;
            this.family = family;
        }

        private Long versionId() { return versionId; }

        private String family() { return family; }
    }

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

    private ApiException defaultsNotInitialized(String kind, String key) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                "数据库未初始化标准配置默认值：" + kind + "/" + key
                        + "，请执行 sql/insert-all-data.sql");
    }

    private String value(Map<String, Object> row, String key) {
        Object value = row.get(key);
        return value == null ? null : value.toString();
    }

    private String string(Map<String, Object> row, String key) { return value(row, key); }

    private Long longValue(Object value) {
        if (value == null) return null;
        if (value instanceof Number) return ((Number) value).longValue();
        try { return Long.valueOf(value.toString()); } catch (NumberFormatException ignored) { return null; }
    }

    private boolean bool(Object value) {
        if (value instanceof Boolean) return (Boolean) value;
        if (value instanceof Number) return ((Number) value).intValue() != 0;
        return value != null && ("1".equals(value.toString()) || "true".equalsIgnoreCase(value.toString()));
    }

    private int number(Object value, int fallback) {
        return value instanceof Number ? ((Number) value).intValue() : fallback;
    }

    private BigDecimal decimalValue(Object value) {
        if (value == null) return null;
        if (value instanceof BigDecimal) return (BigDecimal) value;
        if (value instanceof Number) return new BigDecimal(value.toString());
        try { return new BigDecimal(value.toString()); } catch (NumberFormatException ignored) { return null; }
    }

    private Long nullableLong(JsonNode value) {
        if (value == null || value.isNull() || Java8Compat.isBlank(value.asText())) return null;
        try { return Long.valueOf(value.asText()); } catch (NumberFormatException ignored) { return null; }
    }
}
