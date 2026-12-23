package com.crown.expense.data;

import com.crown.expense.common.ApiException;
import com.crown.expense.common.Java8Compat;
import com.crown.expense.common.Jsons;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class ResourceStore {
    private final JdbcTemplate jdbc;
    private final Jsons jsons;

    public ResourceStore(JdbcTemplate jdbc, Jsons jsons) {
        this.jdbc = jdbc;
        this.jsons = jsons;
    }

    public List<JsonNode> list(String type, Actor actor) {
        return jdbc.query("SELECT payload_json FROM feikong_resource WHERE resource_type=? AND organization_id=? ORDER BY sort_order, created_at, resource_id",
                (rs, row) -> jsons.parse(rs.getString(1)), type, actor.organizationId());
    }

    public List<JsonNode> listByParent(String type, String parentId, Actor actor) {
        return jdbc.query("SELECT payload_json FROM feikong_resource WHERE resource_type=? AND organization_id=? AND parent_id=? ORDER BY sort_order, created_at, resource_id",
                (rs, row) -> jsons.parse(rs.getString(1)), type, actor.organizationId(), parentId);
    }

    public JsonNode get(String type, String id, Actor actor) {
        return jdbc.query("SELECT payload_json FROM feikong_resource WHERE resource_type=? AND resource_id=? AND organization_id=?",
                (rs) -> rs.next() ? jsons.parse(rs.getString(1)) : null, type, id, actor.organizationId());
    }

    public JsonNode save(String type, String id, String parentId, int sortOrder, JsonNode payload, Actor actor) {
        String resourceId = Java8Compat.isBlank(id) ? UUID.randomUUID().toString() : id;
        ObjectNode value = jsons.object(payload);
        value.put("id", resourceId);
        jdbc.update("INSERT INTO feikong_resource(resource_type,resource_id,organization_id,parent_id,sort_order,payload_json,created_by,updated_by) " +
                        "VALUES(?,?,?,?,?,CAST(? AS JSON),?,?) ON DUPLICATE KEY UPDATE parent_id=VALUES(parent_id),sort_order=VALUES(sort_order),payload_json=VALUES(payload_json),updated_by=VALUES(updated_by),updated_at=CURRENT_TIMESTAMP(3)",
                type, resourceId, actor.organizationId(), parentId, sortOrder, jsons.write(value), actor.id(), actor.id());
        return value;
    }

    public void delete(String type, String id, Actor actor) {
        int count = jdbc.update("DELETE FROM feikong_resource WHERE resource_type=? AND resource_id=? AND organization_id=?",
                type, id, actor.organizationId());
        if (count == 0) throw ApiException.notFound("记录不存在");
    }
}
