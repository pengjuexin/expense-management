/**
 * 基础资料请求流程编排。
 */
package com.crown.expense.service.resource.management;

import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.common.PageResult;
import com.crown.expense.service.resource.ResourceService;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Coordinates resource-management use cases that span resource records. */
@Service
public class ResourceManagementServiceImpl implements ResourceManagementService {
    private final ResourceService store;
    private final Jsons jsons;

    public ResourceManagementServiceImpl(ResourceService store, Jsons jsons) {
        this.store = store;
        this.jsons = jsons;
    }

    /** 查询数据；关键参数：type、actor。 */
    public List<JsonNode> list(String type, Actor actor) { return store.list(type, actor); }
    public PageResult<JsonNode> page(String type, int pageNum, int pageSize, String keyword, String status, String department, Actor actor) { return store.page(type, pageNum, pageSize, keyword, status, department, actor); }
    /** 查询数据；关键参数：type、id、actor。 */
    public JsonNode get(String type, String id, Actor actor) { return store.get(type, id, actor); }
    /** 删除数据；关键参数：type、id、actor。 */
    public void delete(String type, String id, Actor actor) { store.delete(type, id, actor); }

    /** 执行业务处理；关键参数：actor。 */
    public Map<String, Object> syncStaff(Actor actor) {
        List<JsonNode> rows = store.list("staff", actor);
        return Map.of("items", rows, "staffCount", rows.size(), "source", "local-database");
    }

    /** 创建或保存数据；关键参数：body、actor。 */
    public Object createStaff(JsonNode body, Actor actor) {
        JsonNode rows = body == null ? null : body.get("rows");
        if (rows != null && rows.isArray()) {
            List<JsonNode> saved = new ArrayList<>();
            rows.forEach(row -> saved.add(save("staff", row, actor)));
            return Map.of("count", saved.size(), "items", saved);
        }
        return save("staff", body, actor);
    }

    /** 执行业务处理；关键参数：actor。 */
    public List<JsonNode> roles(Actor actor) {
        List<JsonNode> roles = new ArrayList<>();
        for (JsonNode role : store.list("role", actor)) {
            ObjectNode row = jsons.object(role);
            row.set("members", jsons.mapper().valueToTree(members(row.path("id").asText(), actor)));
            roles.add(row);
        }
        return roles;
    }

    public PageResult<JsonNode> pageRoles(int pageNum, int pageSize, String keyword, String status, Actor actor) {
        PageResult<JsonNode> page = store.page("role", pageNum, pageSize, keyword, status, null, actor);
        List<JsonNode> roles = new ArrayList<>();
        for (JsonNode role : page.records()) {
            ObjectNode row = jsons.object(role);
            row.set("members", jsons.mapper().valueToTree(members(row.path("id").asText(), actor)));
            roles.add(row);
        }
        return new PageResult<>(page.pageNum(), page.pageSize(), page.total(), roles);
    }

    /** 执行业务处理；关键参数：roleId、actor。 */
    public List<JsonNode> roleMembers(String roleId, Actor actor) { return members(roleId, actor); }

    /** 删除数据；关键参数：roleId、actor。 */
    public void deleteRole(String roleId, Actor actor) {
        store.listByParent("role-member", roleId, actor)
                .forEach(member -> store.delete("role-member", member.path("id").asText(), actor));
        store.delete("role", roleId, actor);
    }

    /** 执行业务处理；关键参数：roleId、body、actor。 */
    public Map<String, Object> assignMembers(String roleId, JsonNode body, Actor actor) {
        if (store.get("role", roleId, actor) == null) throw ApiException.notFound("角色不存在");
        JsonNode ids = body.path("userIds");
        List<JsonNode> saved = new ArrayList<>();
        if (ids.isArray()) for (JsonNode userId : ids) {
            JsonNode existing = store.get("staff", userId.asText(), actor);
            ObjectNode row = existing == null ? jsons.mapper().createObjectNode() : jsons.object(existing);
            row.put("memberId", userId.asText()); row.put("userId", userId.asText());
            row.put("scope", body.path("scope").asText("本人"));
            row.put("id", roleId + ":" + userId.asText());
            saved.add(store.save("role-member", row.path("id").asText(), roleId, 0, row, actor));
        }
        return Map.of("items", saved);
    }

    /** 更新数据；关键参数：roleId、memberId、body、actor。 */
    public JsonNode updateMember(String roleId, String memberId, JsonNode body, Actor actor) {
        String id = roleId + ":" + memberId;
        JsonNode current = store.get("role-member", id, actor);
        if (current == null) throw ApiException.notFound("角色成员不存在");
        ObjectNode next = jsons.object(current); next.set("scope", body.path("scope"));
        return store.save("role-member", id, roleId, 0, next, actor);
    }

    /** 删除数据；关键参数：roleId、body、actor。 */
    public void removeMembers(String roleId, JsonNode body, Actor actor) {
        JsonNode ids = body.path("memberIds");
        if (!ids.isArray()) return;
        ids.forEach(member -> {
            String value = member.isObject() ? member.path("memberId").asText(member.path("id").asText()) : member.asText();
            String key = value.startsWith(roleId + ":") ? value : roleId + ":" + value;
            if (store.get("role-member", key, actor) != null) store.delete("role-member", key, actor);
        });
    }

    /** 执行业务处理；关键参数：actor。 */
    public Map<String, Object> syncOrganizationTree(Actor actor) {
        List<JsonNode> accounts = store.list("account-set", actor);
        List<JsonNode> departments = new ArrayList<>();
        for (JsonNode account : accounts) {
            flattenDepartments(account.path("departments"), account.path("code").asText(), account.path("name").asText(), null, departments);
        }
        return Map.of("accounts", accounts, "accountCount", accounts.size(), "departmentCount", departments.size(), "source", "local-database");
    }

    /** 执行业务处理；关键参数：actor。 */
    public List<JsonNode> departments(Actor actor) {
        List<JsonNode> rows = new ArrayList<>();
        for (JsonNode account : store.list("account-set", actor)) {
            flattenDepartments(account.path("departments"), account.path("code").asText(), account.path("name").asText(), null, rows);
        }
        if (rows.isEmpty()) rows.addAll(store.list("department", actor));
        return rows;
    }

    public JsonNode changeDepartment(String accountId, String departmentId, String parentId, JsonNode body,
                                     boolean delete, Actor actor) {
        JsonNode account = store.get("account-set", accountId, actor);
        if (account == null) throw ApiException.notFound("组织或账套不存在");
        ObjectNode accountCopy = jsons.object(account);
        ArrayNode departments = jsons.array(account.path("departments"));
        String newId = body == null ? departmentId : jsons.text(body, "id", UUID.randomUUID().toString());
        ObjectNode result = body == null ? jsons.mapper().createObjectNode() : withId(body, newId);
        boolean updated;
        if (departmentId == null && parentId == null && !delete) { departments.add(result); updated = true; }
        else if (departmentId == null && parentId != null && !delete) updated = appendDepartmentChild(departments, parentId, result);
        else updated = mutateDepartment(departments, departmentId, result, delete);
        if (!updated) throw ApiException.notFound("部门不存在");
        accountCopy.set("departments", departments);
        store.save("account-set", accountId, null, 0, accountCopy, actor);
        return result;
    }

    /** 创建或保存数据；关键参数：type、body、actor。 */
    public JsonNode save(String type, JsonNode body, Actor actor) {
        String id = jsons.text(body, "id", null);
        return store.save(type, id, null, (int) jsons.number(body, "sortOrder", 0), body, actor);
    }

    /** 执行业务处理；关键参数：body、id。 */
    public ObjectNode withId(JsonNode body, String id) { ObjectNode copy = jsons.object(body); copy.put("id", id); return copy; }

    /** 执行业务处理；关键参数：roleId、actor。 */
    private List<JsonNode> members(String roleId, Actor actor) { return store.listByParent("role-member", roleId, actor); }

    /** 执行业务处理；关键参数：nodes、accountCode、accountName、parentId、target。 */
    private void flattenDepartments(JsonNode nodes, String accountCode, String accountName, String parentId, List<JsonNode> target) {
        if (nodes == null || !nodes.isArray()) return;
        for (JsonNode node : nodes) {
            ObjectNode item = jsons.object(node);
            item.put("accountSetCode", accountCode); item.put("accountSetName", accountName);
            if (parentId != null) item.put("parentId", parentId);
            target.add(item);
            flattenDepartments(node.path("children"), accountCode, accountName, item.path("id").asText(), target);
        }
    }

    /** 执行业务处理；关键参数：nodes、parentId、value。 */
    private boolean appendDepartmentChild(ArrayNode nodes, String parentId, ObjectNode value) {
        for (int i = 0; i < nodes.size(); i++) {
            ObjectNode current = (ObjectNode) nodes.get(i);
            if (parentId.equals(current.path("id").asText())) {
                ArrayNode children = jsons.array(current.path("children")); children.add(value); current.set("children", children); return true;
            }
            ArrayNode children = jsons.array(current.path("children"));
            if (appendDepartmentChild(children, parentId, value)) { current.set("children", children); return true; }
        }
        return false;
    }

    /** 执行业务处理；关键参数：nodes、targetId、value、delete。 */
    private boolean mutateDepartment(ArrayNode nodes, String targetId, ObjectNode value, boolean delete) {
        for (int i = 0; i < nodes.size(); i++) {
            JsonNode current = nodes.get(i);
            if (targetId.equals(current.path("id").asText())) {
                if (delete) nodes.remove(i);
                else {
                    ObjectNode next = jsons.object(value);
                    if (current.has("children")) next.set("children", current.path("children"));
                    nodes.set(i, next);
                }
                return true;
            }
            ArrayNode children = jsons.array(current.path("children"));
            if (mutateDepartment(children, targetId, value, delete)) { ((ObjectNode) current).set("children", children); return true; }
        }
        return false;
    }
}
