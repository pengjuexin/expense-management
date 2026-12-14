/**
 * 配置中心 HTTP 请求入口。
 */
package com.crown.expense.action.config;

import com.crown.expense.service.config.BusinessFieldService;
import com.crown.expense.service.config.ConfigService;
import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.security.Actor;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ConfigAction {
    @Autowired
    private ConfigService configService;
    @Autowired
    private BusinessFieldService businessFieldService;
    @Autowired
    private ActorProvider actors;

    @GetMapping({"/config/catalog/tree", "/config/catalog"})
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<JsonNode> catalog(HttpServletRequest request) { actors.current(request); return ApiEnvelope.ok(configService.catalog(false)); }

    @GetMapping({"/config/catalog/tree/active", "/config/catalog/active"})
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<JsonNode> activeCatalog(HttpServletRequest request) { actors.current(request); return ApiEnvelope.ok(configService.catalog(true)); }

    @GetMapping("/config/application/catalog")
    public ApiEnvelope<JsonNode> applicationCatalog(HttpServletRequest request) {
        actors.current(request);
        return ApiEnvelope.ok(configService.applicationCatalog());
    }

    @GetMapping("/config/application/forms/{nodeId}")
    public ApiEnvelope<JsonNode> applicationForm(@PathVariable String nodeId, HttpServletRequest request) {
        actors.current(request);
        return ApiEnvelope.ok(configService.applicationForm(nodeId));
    }

    @PutMapping({"/config/catalog/tree", "/config/catalog"})
    /** 创建或保存数据；关键参数：body、request。 */
    public ApiEnvelope<JsonNode> saveCatalog(@RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(configService.saveCatalog(body, actors.current(request)));
    }

    @PutMapping("/config/catalog/tree/nodes/{nodeId}/name")
    public ApiEnvelope<Void> renameCatalogNode(@PathVariable String nodeId, @RequestBody JsonNode body, HttpServletRequest request) {
        configService.renameCatalogNode(nodeId, body.path("name").asText(null), actors.current(request));
        return ApiEnvelope.ok(null);
    }

    @PatchMapping("/config/catalog/tree/nodes/{nodeId}/settings")
    public ApiEnvelope<Void> updateCatalogNodeSettings(@PathVariable String nodeId, @RequestBody JsonNode body, HttpServletRequest request) {
        configService.updateCatalogNodeSettings(nodeId, body, actors.current(request));
        return ApiEnvelope.ok(null);
    }

    @PostMapping({"/admin/config/catalog/tree/publish", "/admin/config/catalog/publish"})
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<Map<String, Long>> activateCatalog(HttpServletRequest request) {
        Actor actor = actors.current(request);
        return ApiEnvelope.ok(Map.of("versionId", configService.activateCatalog(actor)));
    }

    @PostMapping("/config/forms/{formId}/account-mappings")
    public ApiEnvelope<JsonNode> createAccountMapping(@PathVariable String formId,
                                                       @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(configService.createAccountMapping(formId, body, actors.current(request)));
    }

    @PutMapping("/config/forms/{formId}/account-mappings/{mappingId}")
    public ApiEnvelope<JsonNode> updateAccountMapping(@PathVariable String formId, @PathVariable String mappingId,
                                                       @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(configService.updateAccountMapping(formId, mappingId, body, actors.current(request)));
    }

    @DeleteMapping("/config/forms/{formId}/account-mappings/{mappingId}")
    public ApiEnvelope<Void> deleteAccountMapping(@PathVariable String formId, @PathVariable String mappingId,
                                                   HttpServletRequest request) {
        configService.deleteAccountMapping(formId, mappingId, actors.current(request));
        return ApiEnvelope.ok(null);
    }

    @GetMapping("/config/business-fields")
    /** 业务字段字典，供表单设计器选择字段映射。 */
    public ApiEnvelope<List<Map<String, Object>>> businessFields(HttpServletRequest request) {
        actors.current(request);
        return ApiEnvelope.ok(businessFieldService.list());
    }

    @GetMapping("/config/ledger-subjects")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<JsonNode> ledgerSubjects(HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(configService.ledgerSubjects());
    }

    @GetMapping("/config/templates")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<List<JsonNode>> templates(HttpServletRequest request) { actors.current(request); return ApiEnvelope.ok(configService.templates()); }

    @PutMapping("/config/templates")
    /** 创建或保存数据；关键参数：body、request。 */
    public ApiEnvelope<Void> saveTemplates(@RequestBody JsonNode body, HttpServletRequest request) {
        configService.saveTemplates(body, actors.current(request)); return ApiEnvelope.ok(null);
    }

    @GetMapping("/config/forms/{key}/active")
    /** 执行业务处理；关键参数：key、request。 */
    public ApiEnvelope<JsonNode> activeForm(@PathVariable String key, HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(configService.form(key, null));
    }

    @GetMapping("/config/forms/{key}/own")
    /** 执行业务处理；关键参数：key、request。 */
    public ApiEnvelope<JsonNode> ownForm(@PathVariable String key, HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(configService.ownForm(key));
    }

    @GetMapping("/config/forms/{key}/versions/{versionId}")
    /** 执行业务处理；关键参数：key、versionId、request。 */
    public ApiEnvelope<JsonNode> formVersion(@PathVariable String key, @PathVariable Long versionId, HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(configService.form(key, versionId));
    }

    @GetMapping("/config/flows/{key}/active")
    /** 执行业务处理；关键参数：key、request。 */
    public ApiEnvelope<JsonNode> activeFlow(@PathVariable String key, HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(configService.flow(key));
    }

    @GetMapping("/config/flows/{key}/own")
    /** 执行业务处理；关键参数：key、request。 */
    public ApiEnvelope<JsonNode> ownFlow(@PathVariable String key, HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(configService.ownFlow(key));
    }

    @PostMapping("/admin/config/forms/{key}/publish")
    /** 执行业务处理；关键参数：key、body、request。 */
    public ApiEnvelope<Map<String, Long>> publishForm(@PathVariable String key, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(Map.of("versionId", configService.publish("form", key, body, actors.current(request))));
    }

    @PostMapping("/admin/config/flows/{key}/publish")
    /** 执行业务处理；关键参数：key、body、request。 */
    public ApiEnvelope<Map<String, Long>> publishFlow(@PathVariable String key, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(Map.of("versionId", configService.publish("flow", key, body, actors.current(request))));
    }
}
