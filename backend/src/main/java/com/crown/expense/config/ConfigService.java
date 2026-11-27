package com.crown.expense.config;

import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class ConfigService {
    private final JdbcTemplate jdbc;
    private final Jsons jsons;

    public ConfigService(JdbcTemplate jdbc, Jsons jsons) {
        this.jdbc = jdbc;
        this.jsons = jsons;
    }

    public JsonNode catalog(boolean active) {
        List<String> values = jdbc.query("SELECT " + (active ? "active_json" : "draft_json") + " FROM feikong_config_catalog WHERE catalog_id=1",
                (rs, row) -> rs.getString(1));
        if (values.isEmpty()) return defaultCatalog();
        return jsons.parse(values.get(0));
    }

    @Transactional
    public JsonNode saveCatalog(JsonNode catalog, Actor actor) {
        JsonNode normalized = catalog == null || !catalog.isArray() ? jsons.mapper().createArrayNode() : catalog;
        jdbc.update("INSERT INTO feikong_config_catalog(catalog_id,draft_json,active_json,revision,updated_by) VALUES(1,CAST(? AS JSON),CAST(? AS JSON),1,?) " +
                        "ON DUPLICATE KEY UPDATE draft_json=VALUES(draft_json),revision=revision+1,updated_by=VALUES(updated_by),updated_at=CURRENT_TIMESTAMP(3)",
                jsons.write(normalized), jsons.write(normalized), actor.id());
        return normalized;
    }

    @Transactional
    public long activateCatalog(Actor actor) {
        jdbc.update("INSERT INTO feikong_config_catalog(catalog_id,draft_json,active_json,revision,updated_by) VALUES(1,CAST(? AS JSON),CAST(? AS JSON),1,?) " +
                        "ON DUPLICATE KEY UPDATE active_json=draft_json,revision=revision+1,updated_by=VALUES(updated_by),updated_at=CURRENT_TIMESTAMP(3)",
                jsons.write(defaultCatalog()), jsons.write(defaultCatalog()), actor.id());
        return jdbc.queryForObject("SELECT revision FROM feikong_config_catalog WHERE catalog_id=1", Long.class);
    }

    public JsonNode form(String key, Long version) {
        String resolved = resolveConfigKey(key, "form");
        long selectedVersion = version == null ? activeVersionId(key, "form") : version;
        JsonNode row = selectedVersion == 1L ? null : byVersion("form", resolved, selectedVersion);
        if (version != null && selectedVersion != 1L && row == null) throw ApiException.notFound("指定的表单版本不存在");
        if (row != null) return row;
        String defaultKey = inheritsFromParent(key, "form") ? resolved : key;
        return defaultFormForNode(defaultKey, familyOf(key));
    }

    public JsonNode flow(String key) {
        String resolved = resolveConfigKey(key, "flow");
        long selectedVersion = activeVersionId(key, "flow");
        JsonNode row = selectedVersion == 1L ? null : byVersion("flow", resolved, selectedVersion);
        if (row != null) return row;
        return inheritsFromParent(key, "flow") ? defaultFlow(resolved, resolved) : defaultFlow(key, key);
    }

    public JsonNode ownForm(String key) { return ownConfig(key, "form"); }

    public JsonNode ownFlow(String key) { return ownConfig(key, "flow"); }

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
    public long publish(String kind, String key, JsonNode value, Actor actor) {
        int next = jdbc.queryForObject("SELECT COALESCE(MAX(version_no),0)+1 FROM feikong_config_version WHERE config_kind=? AND config_key=?", Integer.class, kind, key);
        ObjectNode config = jsons.object(value);
        String versionField = "form".equals(kind) ? "formVersionId" : "flowVersionId";
        config.put(versionField, next);
        jdbc.update("INSERT INTO feikong_config_version(config_kind,config_key,version_no,config_json,created_by) VALUES(?,?,?,?,?)",
                kind, key, next, jsons.write(config), actor.id());
        Long versionId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        if (versionId == null) throw new IllegalStateException("配置版本号生成失败");
        config.put(versionField, versionId);
        jdbc.update("UPDATE feikong_config_version SET config_json=CAST(? AS JSON) WHERE version_id=?", jsons.write(config), versionId);
        return versionId;
    }

    public JsonNode latest(String kind, String key) {
        List<String> values = jdbc.query("SELECT config_json FROM feikong_config_version WHERE config_kind=? AND config_key=? ORDER BY version_no DESC LIMIT 1",
                (rs, row) -> rs.getString(1), kind, key);
        return values.isEmpty() ? null : jsons.parse(values.get(0));
    }

    public JsonNode byVersion(String kind, String key, Long version) {
        // version_id is globally unique. Historical reads must not resolve through
        // today's inheritance tree, which may differ from the tree at submission time.
        List<String> values = jdbc.query("SELECT config_json FROM feikong_config_version WHERE config_kind=? AND version_id=?",
                (rs, row) -> rs.getString(1), kind, version);
        return values.isEmpty() ? null : jsons.parse(values.get(0));
    }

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

    private boolean inheritsFromParent(String requested, String kind) {
        return inheritsFromParent(find(catalog(true), requested, new ArrayList<>()), kind);
    }

    private boolean inheritsFromParent(Match match, String kind) {
        if (match == null || match.ancestors().size() <= 1) return false;
        String ownField = "form".equals(kind) ? "ownForm" : "ownFlow";
        if (match.node().hasNonNull(ownField)) return !match.node().path(ownField).asBoolean(false);
        // Missing inheritance flags default to the node's own configuration.
        return false;
    }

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

    public List<JsonNode> templates() {
        Integer saved = jdbc.queryForObject("SELECT COUNT(*) FROM feikong_config_template_state WHERE state_id=1", Integer.class);
        if (saved != null && saved > 0) {
            return jdbc.query("SELECT template_json FROM feikong_config_template ORDER BY template_id",
                    (rs, row) -> jsons.parse(rs.getString(1)));
        }
        List<JsonNode> result = jdbc.query("SELECT config_json FROM feikong_config_default WHERE config_kind='template' ORDER BY sort_order,config_key",
                (rs, row) -> jsons.parse(rs.getString(1)));
        if (result.isEmpty()) throw defaultsNotInitialized("template", "*");
        return result;
    }

    public JsonNode accountSubjects() {
        return standardDefault("subjects", "u9-chart");
    }

    @Transactional
    public void saveTemplates(JsonNode values, Actor actor) {
        jdbc.update("INSERT INTO feikong_config_template_state(state_id,updated_by) VALUES(1,?) " +
                "ON DUPLICATE KEY UPDATE updated_by=VALUES(updated_by),updated_at=CURRENT_TIMESTAMP(3)", actor.id());
        jdbc.update("DELETE FROM feikong_config_template");
        if (values != null && values.isArray()) for (JsonNode value : values) {
            String id = jsons.text(value, "id", java.util.UUID.randomUUID().toString());
            jdbc.update("INSERT INTO feikong_config_template(template_id,template_json,updated_by) VALUES(?,CAST(? AS JSON),?)",
                    id, jsons.write(value), actor.id());
        }
    }

    private record Match(JsonNode node, List<JsonNode> ancestors) { }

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

    private String familyOf(String id) {
        Match match = find(catalog(true), id, new ArrayList<>());
        if (match != null) return jsons.text(match.node(), "family", match.ancestors().get(0).path("id").asText());
        return id;
    }

    private JsonNode defaultCatalog() {
        return standardDefault("catalog", "default");
    }

    private JsonNode defaultFormForNode(String key, String family) {
        Match match = find(catalog(true), key, new ArrayList<>());
        if (match != null && "folder".equals(match.node().path("kind").asText())) {
            return defaultFolderForm(family);
        }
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
        List<String> rows = jdbc.query("SELECT config_json FROM feikong_config_default WHERE config_kind=? AND config_key=?",
                (rs, row) -> rs.getString(1), kind, key);
        return rows.isEmpty() ? null : jsons.parse(rows.get(0));
    }

    private ApiException defaultsNotInitialized(String kind, String key) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                "数据库未初始化标准配置默认值：" + kind + "/" + key + "，请执行 db/seed-config-defaults.sql");
    }

}
