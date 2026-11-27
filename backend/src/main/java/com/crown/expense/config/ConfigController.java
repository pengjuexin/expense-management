package com.crown.expense.config;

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
    private final ConfigService configs;
    private final ActorProvider actors;

    public ConfigController(ConfigService configs, ActorProvider actors) {
        this.configs = configs;
        this.actors = actors;
    }

    @GetMapping("/config/catalog")
    public ApiEnvelope<JsonNode> catalog(HttpServletRequest request) { actors.current(request); return ApiEnvelope.ok(configs.catalog(false)); }

    @GetMapping("/config/catalog/active")
    public ApiEnvelope<JsonNode> activeCatalog(HttpServletRequest request) { actors.current(request); return ApiEnvelope.ok(configs.catalog(true)); }

    @PutMapping("/config/catalog")
    public ApiEnvelope<JsonNode> saveCatalog(@RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(configs.saveCatalog(body, actors.current(request)));
    }

    @PostMapping("/admin/config/catalog/publish")
    public ApiEnvelope<Map<String, Long>> activateCatalog(HttpServletRequest request) {
        Actor actor = actors.current(request);
        return ApiEnvelope.ok(Map.of("versionId", configs.activateCatalog(actor)));
    }

    @GetMapping("/config/defaults/subjects")
    public ApiEnvelope<JsonNode> accountSubjects(HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(configs.accountSubjects());
    }

    @GetMapping("/config/templates")
    public ApiEnvelope<List<JsonNode>> templates(HttpServletRequest request) { actors.current(request); return ApiEnvelope.ok(configs.templates()); }

    @PutMapping("/config/templates")
    public ApiEnvelope<Void> saveTemplates(@RequestBody JsonNode body, HttpServletRequest request) {
        configs.saveTemplates(body, actors.current(request)); return ApiEnvelope.ok(null);
    }

    @GetMapping("/config/forms/{key}/active")
    public ApiEnvelope<JsonNode> activeForm(@PathVariable String key, HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(configs.form(key, null));
    }

    @GetMapping("/config/forms/{key}/own")
    public ApiEnvelope<JsonNode> ownForm(@PathVariable String key, HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(configs.ownForm(key));
    }

    @GetMapping("/config/forms/{key}/versions/{versionId}")
    public ApiEnvelope<JsonNode> formVersion(@PathVariable String key, @PathVariable Long versionId, HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(configs.form(key, versionId));
    }

    @GetMapping("/config/flows/{key}/active")
    public ApiEnvelope<JsonNode> activeFlow(@PathVariable String key, HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(configs.flow(key));
    }

    @GetMapping("/config/flows/{key}/own")
    public ApiEnvelope<JsonNode> ownFlow(@PathVariable String key, HttpServletRequest request) {
        actors.current(request); return ApiEnvelope.ok(configs.ownFlow(key));
    }

    @PostMapping("/admin/config/forms/{key}/publish")
    public ApiEnvelope<Map<String, Long>> publishForm(@PathVariable String key, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(Map.of("versionId", configs.publish("form", key, body, actors.current(request))));
    }

    @PostMapping("/admin/config/flows/{key}/publish")
    public ApiEnvelope<Map<String, Long>> publishFlow(@PathVariable String key, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(Map.of("versionId", configs.publish("flow", key, body, actors.current(request))));
    }
}
