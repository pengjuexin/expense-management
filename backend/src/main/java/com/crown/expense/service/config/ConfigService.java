/**
 * 业务服务接口：定义配置域（目录、表单、流程、模板）的业务操作契约，由 ConfigServiceImpl 实现。
 */
package com.crown.expense.service.config;

import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public interface ConfigService {
    /** 执行业务处理；关键参数：active。 */
    JsonNode catalog(boolean active);
    JsonNode applicationCatalog();
    JsonNode documentOptions(String nodeId, boolean includePreapprovalTypes);
    JsonNode applicationForm(String nodeId);

    /** 创建或保存数据；关键参数：catalog、actor。 */
    JsonNode saveCatalog(JsonNode catalog, Actor actor);

    /** 只更新指定目录或表单节点的显示名称。 */
    void renameCatalogNode(String nodeId, String nodeName, Actor actor);

    /** 只更新指定目录/表单节点传入的设置字段。 */
    void updateCatalogNodeSettings(String nodeId, JsonNode settings, Actor actor);

    /** 执行业务处理；关键参数：actor。 */
    long activateCatalog(Actor actor);

    /** 保存单条科目映射，避免客户端提交整份配置目录。 */
    JsonNode createAccountMapping(String formId, JsonNode mapping, Actor actor);

    JsonNode updateAccountMapping(String formId, String mappingId, JsonNode mapping, Actor actor);

    /** 删除指定表单下的一条科目映射。 */
    void deleteAccountMapping(String formId, String mappingId, Actor actor);

    /** 执行业务处理；关键参数：key、version。 */
    JsonNode form(String key, Long version);

    /** 执行业务处理；关键参数：key。 */
    JsonNode flow(String key);

    /** 执行业务处理；关键参数：key。 */
    JsonNode ownForm(String key);

    /** 执行业务处理；关键参数：key。 */
    JsonNode ownFlow(String key);

    /** 执行业务处理；关键参数：kind、key、value、actor。 */
    long publish(String kind, String key, JsonNode value, Actor actor);

    /** 执行业务处理；关键参数：kind、key。 */
    JsonNode latest(String kind, String key);

    /** 执行业务处理；关键参数：kind、key、version。 */
    JsonNode byVersion(String kind, String key, Long version);

    /** 执行业务处理；关键参数：requested、kind。 */
    String resolveConfigKey(String requested, String kind);

    /** 执行业务处理；无输入参数。 */
    List<JsonNode> templates();

    /** 执行业务处理；无输入参数。 */
    JsonNode ledgerSubjects();

    /** 创建或保存数据；关键参数：values、actor。 */
    void saveTemplates(JsonNode values, Actor actor);
}
