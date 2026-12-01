/**
 * HTTP 请求入口：接收并校验请求参数，委托流程层处理后返回结果。
 */
package com.crown.expense.action.config;

import com.crown.expense.process.config.ConfigProcess;
import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.security.Actor;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ConfigController {
    private final ConfigProcess process;
    private final ActorProvider actors;

    public ConfigController(ConfigProcess process, ActorProvider actors) {
        this.process = process;
        this.actors = actors;
    }

    @GetMapping("/config/catalog")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<JsonNode> catalog(HttpServletRequest request) { actors.current(request); return ApiEnvelope.ok(process.catalog(false)); }

    @GetMapping("/config/catalog/active")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<JsonNode> activeCatalog(HttpServletRequest request) { actors.current(request); return ApiEnvelope.ok(process.catalog(true)); }

    @PutMapping("/config/catalog")
    /** 创建或保存数据；关键参数：body、request。 */
    public ApiEnvelope<JsonNode> saveCatalog(@RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(process.saveCatalog(body, actors.current(request)));
    }

    @PostMapping("/admin/config/catalog/publish")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<Map<String, Long>> activateCatalog(HttpServletRequest request) {
        Actor actor = actors.current(request);
        return ApiEnvelope.ok(Map.of("versionId", process.activateCatalog(actor)));
    }

    @GetMapping("/config/defaults/subjects")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<JsonNode> accountSubjects(HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(process.accountSubjects());
    }

    @GetMapping("/config/templates")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<List<JsonNode>> templates(HttpServletRequest request) { actors.current(request); return ApiEnvelope.ok(process.templates()); }

    @PutMapping("/config/templates")
    /** 创建或保存数据；关键参数：body、request。 */
    public ApiEnvelope<Void> saveTemplates(@RequestBody JsonNode body, HttpServletRequest request) {
        process.saveTemplates(body, actors.current(request)); return ApiEnvelope.ok(null);
    }

    @GetMapping("/config/forms/{key}/active")
    /** 执行业务处理；关键参数：key、request。 */
    public ApiEnvelope<JsonNode> activeForm(@PathVariable String key, HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(process.form(key, null));
    }

    @GetMapping("/config/forms/{key}/own")
    /** 执行业务处理；关键参数：key、request。 */
    public ApiEnvelope<JsonNode> ownForm(@PathVariable String key, HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(process.ownForm(key));
    }

    @GetMapping("/config/forms/{key}/versions/{versionId}")
    /** 执行业务处理；关键参数：key、versionId、request。 */
    public ApiEnvelope<JsonNode> formVersion(@PathVariable String key, @PathVariable Long versionId, HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(process.form(key, versionId));
    }

    @GetMapping("/config/flows/{key}/active")
    /** 执行业务处理；关键参数：key、request。 */
    public ApiEnvelope<JsonNode> activeFlow(@PathVariable String key, HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(process.flow(key));
    }

    @GetMapping("/config/flows/{key}/own")
    /** 执行业务处理；关键参数：key、request。 */
    public ApiEnvelope<JsonNode> ownFlow(@PathVariable String key, HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(process.ownFlow(key));
    }

    @PostMapping("/admin/config/forms/{key}/publish")
    /** 执行业务处理；关键参数：key、body、request。 */
    public ApiEnvelope<Map<String, Long>> publishForm(@PathVariable String key, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(Map.of("versionId", process.publish("form", key, body, actors.current(request))));
    }

    @PostMapping("/admin/config/flows/{key}/publish")
    /** 执行业务处理；关键参数：key、body、request。 */
    public ApiEnvelope<Map<String, Long>> publishFlow(@PathVariable String key, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(Map.of("versionId", process.publish("flow", key, body, actors.current(request))));
    }
}
