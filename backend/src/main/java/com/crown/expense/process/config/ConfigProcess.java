/**
 * 请求流程编排：连接请求入口与业务服务，组织单次业务操作。
 */
package com.crown.expense.process.config;

import com.crown.expense.service.config.ConfigService;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.util.List;

/** Application entry point for configuration management use cases. */
@Service
public class ConfigProcess {
    private final ConfigService configs;

    public ConfigProcess(ConfigService configs) { this.configs = configs; }

    /** 执行业务处理；关键参数：active。 */
    public JsonNode catalog(boolean active) { return configs.catalog(active); }
    /** 创建或保存数据；关键参数：body、actor。 */
    public JsonNode saveCatalog(JsonNode body, Actor actor) { return configs.saveCatalog(body, actor); }
    /** 执行业务处理；关键参数：actor。 */
    public long activateCatalog(Actor actor) { return configs.activateCatalog(actor); }
    /** 执行业务处理；无输入参数。 */
    public JsonNode accountSubjects() { return configs.accountSubjects(); }
    /** 执行业务处理；无输入参数。 */
    public List<JsonNode> templates() { return configs.templates(); }
    /** 创建或保存数据；关键参数：body、actor。 */
    public void saveTemplates(JsonNode body, Actor actor) { configs.saveTemplates(body, actor); }
    /** 执行业务处理；关键参数：key、version。 */
    public JsonNode form(String key, Long version) { return configs.form(key, version); }
    /** 执行业务处理；关键参数：key。 */
    public JsonNode ownForm(String key) { return configs.ownForm(key); }
    /** 执行业务处理；关键参数：key。 */
    public JsonNode flow(String key) { return configs.flow(key); }
    /** 执行业务处理；关键参数：key。 */
    public JsonNode ownFlow(String key) { return configs.ownFlow(key); }
    /** 执行业务处理；关键参数：kind、key、body、actor。 */
    public long publish(String kind, String key, JsonNode body, Actor actor) { return configs.publish(kind, key, body, actor); }
}
