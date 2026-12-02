/**
 * 业务服务实现：组织范围内可配置业务资料的持久化，通过 Mapper 访问数据。
 */
package com.crown.expense.service.resource.impl;

import com.crown.expense.dao.resource.ResourceMapper;
import com.crown.expense.common.Jsons;
import com.crown.expense.security.Actor;
import com.crown.expense.service.resource.ResourceService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/** Organization-scoped persistence for configurable business resources. */
@Repository
public class ResourceServiceImpl implements ResourceService {
    private final ResourceMapper mapper;
    private final Jsons jsons;

    public ResourceServiceImpl(ResourceMapper mapper, Jsons jsons) {
        this.mapper = mapper;
        this.jsons = jsons;
    }

    /** 查询数据；关键参数：type、actor。 */
    @Override
    public List<JsonNode> list(String type, Actor actor) {
        return mapper.selectByType(type, actor.organizationId()).stream().map(jsons::parse).toList();
    }

    /** 查询数据；关键参数：type、parentId、actor。 */
    @Override
    public List<JsonNode> listByParent(String type, String parentId, Actor actor) {
        return mapper.selectByParent(type, parentId, actor.organizationId()).stream().map(jsons::parse).toList();
    }

    /** 查询数据；关键参数：type、id、actor。 */
    @Override
    public JsonNode get(String type, String id, Actor actor) {
        List<String> rows = mapper.selectOne(type, id, actor.organizationId());
        return rows.isEmpty() ? null : jsons.parse(rows.get(0));
    }

    /** 创建或保存数据；关键参数：type、id、parentId、sortOrder、payload、actor。 */
    @Override
    public JsonNode save(String type, String id, String parentId, int sortOrder, JsonNode payload, Actor actor) {
        String resourceId = id == null || id.isBlank() ? UUID.randomUUID().toString() : id;
        ObjectNode stored = payload != null && payload.isObject() ? ((ObjectNode) payload).deepCopy() : jsons.mapper().createObjectNode();
        stored.put("id", resourceId);
        if (parentId != null) stored.put("parentId", parentId);
        stored.put("sortOrder", sortOrder);
        mapper.upsert(type, resourceId, actor.organizationId(), parentId, sortOrder, jsons.write(stored), actor.id());
        return stored;
    }

    /** 删除数据；关键参数：type、id、actor。 */
    @Override
    public void delete(String type, String id, Actor actor) {
        mapper.delete(type, id, actor.organizationId());
    }
}
