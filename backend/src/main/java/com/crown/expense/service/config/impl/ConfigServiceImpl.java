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
    public JsonNode catalog(boolean active) {
        List<String> values = mapper.selectCatalog(active);
        if (values.isEmpty()) return defaultCatalog();
        return jsons.parse(values.get(0));
    }

    @Transactional
    /** 创建或保存数据；关键参数：catalog、actor。 */
    @Override
    public JsonNode saveCatalog(JsonNode catalog, Actor actor) {
        JsonNode normalized = catalog == null || !catalog.isArray() ? jsons.mapper().createArrayNode() : catalog;
        mapper.saveCatalog(jsons.write(normalized), actor.id());
        return normalized;
    }

    @Transactional
    /** 执行业务处理；关键参数：actor。 */
    @Override
    public long activateCatalog(Actor actor) {
        mapper.activateCatalog(jsons.write(defaultCatalog()), actor.id());
        return mapper.catalogRevision();
    }

    /** 仅更新请求指定的单条映射，目录读取与合并在后端完成。 */
    @Override
    @Transactional
    public JsonNode saveAccountMapping(String formId, String mappingId, JsonNode mapping, Actor actor) {
        if (mapping == null || !mapping.isObject()) throw ApiException.badRequest("科目映射内容不能为空");
        JsonNode catalog = catalog(false);
        Match match = find(catalog, formId, new ArrayList<>());
        if (match == null || !"form".equals(match.node().path("kind").asText())) throw ApiException.notFound("单据表单不存在");
        ObjectNode form = (ObjectNode) match.node();
        ArrayNode mappings = jsons.array(form.path("accountMappings"));
        ObjectNode saved = jsons.object(mapping);
        saved.put("id", mappingId);
        saved.put("feeType", form.path("name").asText());
        int existingIndex = -1;
        for (int i = 0; i < mappings.size(); i++) {
            if (mappingId.equals(mappings.get(i).path("id").asText())) { existingIndex = i; break; }
        }
        if (existingIndex < 0) mappings.add(saved); else mappings.set(existingIndex, saved);
        form.set("accountMappings", mappings);
        persistCatalog(catalog, actor);
        return saved;
    }

    /** 删除单条科目映射并发布目录。 */
    @Override
    @Transactional
    public void deleteAccountMapping(String formId, String mappingId, Actor actor) {
        JsonNode catalog = catalog(false);
        Match match = find(catalog, formId, new ArrayList<>());
        if (match == null || !"form".equals(match.node().path("kind").asText())) throw ApiException.notFound("单据表单不存在");
        ObjectNode form = (ObjectNode) match.node();
        ArrayNode mappings = jsons.array(form.path("accountMappings"));
        boolean removed = false;
        for (int i = mappings.size() - 1; i >= 0; i--) {
            if (mappingId.equals(mappings.get(i).path("id").asText())) { mappings.remove(i); removed = true; }
        }
        if (!removed) throw ApiException.notFound("科目映射不存在");
        form.set("accountMappings", mappings);
        persistCatalog(catalog, actor);
    }

    private void persistCatalog(JsonNode catalog, Actor actor) {
        mapper.saveCatalog(jsons.write(catalog), actor.id());
        mapper.activateCatalog(jsons.write(defaultCatalog()), actor.id());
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
        Match match = find(catalog(true), key, new ArrayList<>());
        String configKey = match == null ? key : jsons.text(match.node(), "formId", match.node().path("id").asText(key));
        String versionField = "form".equals(kind) ? "activeFormVersionId" : "activeFlowVersionId";
        long version = match == null ? 1L : match.node().path(versionField).asLong(1L);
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
        if (match == null) return 1L;
        String versionField = "form".equals(kind) ? "activeFormVersionId" : "activeFlowVersionId";
        if (!inheritsFromParent(match, kind)) return match.node().path(versionField).asLong(1L);
        String ownField = "form".equals(kind) ? "ownForm" : "ownFlow";
        for (int i = match.ancestors().size() - 2; i >= 0; i--) {
            JsonNode ancestor = match.ancestors().get(i);
            if (ancestor.path(ownField).asBoolean(false)) return ancestor.path(versionField).asLong(1L);
        }
        // A node may retain a stale version id after switching back to inheritance.
        // If no ancestor owns a version, resolve to the standard default instead.
        return 1L;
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
                "数据库未初始化标准配置默认值：" + kind + "/" + key + "，请执行 db/seed-config-defaults.sql");
    }
}
