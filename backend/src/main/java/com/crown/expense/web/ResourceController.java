package com.crown.expense.web;

import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.data.ResourceStore;
import com.crown.expense.security.Actor;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ResourceController {
    private final ResourceStore store;
    private final Jsons jsons;
    private final ActorProvider actors;

    public ResourceController(ResourceStore store, Jsons jsons, ActorProvider actors) {
        this.store = store;
        this.jsons = jsons;
        this.actors = actors;
    }

    @GetMapping("/settings/staff")
    public ApiEnvelope<List<JsonNode>> staff(HttpServletRequest request) { return ApiEnvelope.ok(store.list("staff", actors.current(request))); }

    @PostMapping("/settings/staff/sync")
    public ApiEnvelope<Map<String, Object>> syncStaff(HttpServletRequest request) {
        List<JsonNode> rows = store.list("staff", actors.current(request));
        return ApiEnvelope.ok(Map.of("items", rows, "staffCount", rows.size(), "source", "local-database"));
    }

    @PostMapping("/settings/staff")
    public ApiEnvelope<?> createStaff(@RequestBody JsonNode body, HttpServletRequest request) {
        Actor actor = actors.current(request);
        JsonNode rows = body == null ? null : body.get("rows");
        if (rows != null && rows.isArray()) {
            List<JsonNode> saved = new ArrayList<>();
            rows.forEach(row -> saved.add(save("staff", row, actor)));
            return ApiEnvelope.ok(java.util.Map.of("count", saved.size(), "items", saved));
        }
        return ApiEnvelope.ok(save("staff", body, actor));
    }

    @PutMapping("/settings/staff/{id}")
    public ApiEnvelope<JsonNode> updateStaff(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(save("staff", withId(body, id), actors.current(request)));
    }

    @DeleteMapping("/settings/staff/{id}")
    public ApiEnvelope<Void> deleteStaff(@PathVariable String id, HttpServletRequest request) {
        store.delete("staff", id, actors.current(request)); return ApiEnvelope.ok(null);
    }

    @GetMapping("/settings/roles")
    public ApiEnvelope<List<JsonNode>> roles(HttpServletRequest request) {
        Actor actor = actors.current(request);
        List<JsonNode> roles = new ArrayList<>();
        for (JsonNode role : store.list("role", actor)) {
            ObjectNode row = jsons.object(role); row.set("members", jsons.mapper().valueToTree(members(row.path("id").asText(), actor))); roles.add(row);
        }
        return ApiEnvelope.ok(roles);
    }

    @PostMapping("/settings/roles")
    public ApiEnvelope<JsonNode> createRole(@RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(save("role", body, actors.current(request))); }

    @PutMapping("/settings/roles/{id}")
    public ApiEnvelope<JsonNode> updateRole(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(save("role", withId(body, id), actors.current(request))); }

    @DeleteMapping("/settings/roles/{id}")
    public ApiEnvelope<Void> deleteRole(@PathVariable String id, HttpServletRequest request) {
        Actor actor = actors.current(request);
        store.listByParent("role-member", id, actor).forEach(member -> store.delete("role-member", member.path("id").asText(), actor));
        store.delete("role", id, actor); return ApiEnvelope.ok(null);
    }

    @GetMapping("/settings/roles/{id}/members")
    public ApiEnvelope<List<JsonNode>> roleMembers(@PathVariable String id, HttpServletRequest request) { return ApiEnvelope.ok(members(id, actors.current(request))); }

    @PostMapping("/settings/roles/{id}/members")
    public ApiEnvelope<?> assignMembers(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        Actor actor = actors.current(request);
        if (store.get("role", id, actor) == null) throw ApiException.notFound("角色不存在");
        JsonNode ids = body.path("userIds");
        List<JsonNode> saved = new ArrayList<>();
        if (ids.isArray()) for (JsonNode userId : ids) {
            JsonNode existing = store.get("staff", userId.asText(), actor);
            ObjectNode row = existing == null ? jsons.mapper().createObjectNode() : jsons.object(existing);
            row.put("memberId", userId.asText()); row.put("userId", userId.asText());
            row.put("scope", body.path("scope").asText("本人"));
            row.put("id", id + ":" + userId.asText());
            saved.add(store.save("role-member", row.path("id").asText(), id, 0, row, actor));
        }
        return ApiEnvelope.ok(java.util.Map.of("items", saved));
    }

    @PutMapping("/settings/roles/{roleId}/members/{memberId}")
    public ApiEnvelope<JsonNode> updateMember(@PathVariable String roleId, @PathVariable String memberId,
                                               @RequestBody JsonNode body, HttpServletRequest request) {
        Actor actor = actors.current(request);
        String id = roleId + ":" + memberId;
        JsonNode current = store.get("role-member", id, actor);
        if (current == null) throw ApiException.notFound("角色成员不存在");
        ObjectNode next = jsons.object(current); next.set("scope", body.path("scope"));
        return ApiEnvelope.ok(store.save("role-member", id, roleId, 0, next, actor));
    }

    @DeleteMapping("/settings/roles/{roleId}/members/{memberId}")
    public ApiEnvelope<Void> removeMember(@PathVariable String roleId, @PathVariable String memberId, HttpServletRequest request) {
        store.delete("role-member", roleId + ":" + memberId, actors.current(request)); return ApiEnvelope.ok(null);
    }

    @PostMapping("/settings/roles/{id}/members/bulk-delete")
    public ApiEnvelope<Void> removeMembers(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        Actor actor = actors.current(request); JsonNode ids = body.path("memberIds");
        if (ids.isArray()) ids.forEach(member -> {
            String value = member.isObject() ? member.path("memberId").asText(member.path("id").asText()) : member.asText();
            String key = value.startsWith(id + ":") ? value : id + ":" + value;
            JsonNode current = store.get("role-member", key, actor); if (current != null) store.delete("role-member", key, actor);
        });
        return ApiEnvelope.ok(null);
    }

    @GetMapping("/settings/accounts")
    public ApiEnvelope<List<JsonNode>> accounts(HttpServletRequest request) { return ApiEnvelope.ok(store.list("account-set", actors.current(request))); }

    @PostMapping("/settings/accounts")
    public ApiEnvelope<JsonNode> createAccount(@RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(save("account-set", body, actors.current(request))); }

    @PutMapping("/settings/accounts/{id}")
    public ApiEnvelope<JsonNode> updateAccount(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(save("account-set", withId(body, id), actors.current(request))); }

    @DeleteMapping("/settings/accounts/{id}")
    public ApiEnvelope<Void> deleteAccount(@PathVariable String id, HttpServletRequest request) { store.delete("account-set", id, actors.current(request)); return ApiEnvelope.ok(null); }

    @PostMapping("/settings/accounts/{accountId}/departments")
    public ApiEnvelope<JsonNode> addDepartment(@PathVariable String accountId, @RequestBody JsonNode body, HttpServletRequest request) {
        return changeDepartment(accountId, null, null, body, false, actors.current(request));
    }

    @PostMapping("/settings/accounts/{accountId}/departments/{parentId}/children")
    public ApiEnvelope<JsonNode> addChildDepartment(@PathVariable String accountId, @PathVariable String parentId, @RequestBody JsonNode body, HttpServletRequest request) {
        return changeDepartment(accountId, null, parentId, body, false, actors.current(request));
    }

    @PutMapping("/settings/accounts/{accountId}/departments/{departmentId}")
    public ApiEnvelope<JsonNode> updateDepartment(@PathVariable String accountId, @PathVariable String departmentId, @RequestBody JsonNode body, HttpServletRequest request) {
        return changeDepartment(accountId, departmentId, null, body, false, actors.current(request));
    }

    @DeleteMapping("/settings/accounts/{accountId}/departments/{departmentId}")
    public ApiEnvelope<JsonNode> deleteDepartment(@PathVariable String accountId, @PathVariable String departmentId, HttpServletRequest request) {
        return changeDepartment(accountId, departmentId, null, null, true, actors.current(request));
    }

    @GetMapping("/settings/organization-tree")
    public ApiEnvelope<List<JsonNode>> organizationTree(HttpServletRequest request) { return accounts(request); }

    @PostMapping("/settings/organization-tree/sync")
    public ApiEnvelope<Map<String, Object>> syncOrganizationTree(HttpServletRequest request) {
        Actor actor = actors.current(request);
        List<JsonNode> accounts = store.list("account-set", actor);
        List<JsonNode> departments = new ArrayList<>();
        for (JsonNode account : accounts) {
            flattenDepartments(account.path("departments"), account.path("code").asText(), account.path("name").asText(), null, departments);
        }
        return ApiEnvelope.ok(Map.of("accounts", accounts, "accountCount", accounts.size(), "departmentCount", departments.size(), "source", "local-database"));
    }

    @GetMapping("/directory/departments")
    public ApiEnvelope<List<JsonNode>> departments(HttpServletRequest request) {
        Actor actor = actors.current(request); List<JsonNode> rows = new ArrayList<>();
        for (JsonNode account : store.list("account-set", actor)) {
            flattenDepartments(account.path("departments"), account.path("code").asText(), account.path("name").asText(), null, rows);
        }
        if (rows.isEmpty()) rows.addAll(store.list("department", actor));
        return ApiEnvelope.ok(rows);
    }

    @GetMapping("/settings/suppliers")
    public ApiEnvelope<List<JsonNode>> suppliers(HttpServletRequest request) { return ApiEnvelope.ok(store.list("supplier", actors.current(request))); }

    @PostMapping("/settings/suppliers")
    public ApiEnvelope<JsonNode> createSupplier(@RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(save("supplier", body, actors.current(request))); }

    @PutMapping("/settings/suppliers/{id}")
    public ApiEnvelope<JsonNode> updateSupplier(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(save("supplier", withId(body, id), actors.current(request))); }

    @DeleteMapping("/settings/suppliers/{id}")
    public ApiEnvelope<Void> deleteSupplier(@PathVariable String id, HttpServletRequest request) {
        store.delete("supplier", id, actors.current(request)); return ApiEnvelope.ok(null);
    }

    @GetMapping("/settings/projects")
    public ApiEnvelope<List<JsonNode>> managedProjects(HttpServletRequest request) { return ApiEnvelope.ok(store.list("managed-project", actors.current(request))); }

    @PostMapping("/settings/projects")
    public ApiEnvelope<JsonNode> createManagedProject(@RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(save("managed-project", body, actors.current(request))); }

    @PutMapping("/settings/projects/{id}")
    public ApiEnvelope<JsonNode> updateManagedProject(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(save("managed-project", withId(body, id), actors.current(request))); }

    @DeleteMapping("/settings/projects/{id}")
    public ApiEnvelope<Void> deleteManagedProject(@PathVariable String id, HttpServletRequest request) {
        store.delete("managed-project", id, actors.current(request)); return ApiEnvelope.ok(null);
    }

    private JsonNode save(String type, JsonNode body, Actor actor) {
        String id = jsons.text(body, "id", null);
        return store.save(type, id, null, (int) jsons.number(body, "sortOrder", 0), body, actor);
    }

    private ObjectNode withId(JsonNode body, String id) { ObjectNode copy = jsons.object(body); copy.put("id", id); return copy; }

    private List<JsonNode> members(String roleId, Actor actor) { return store.listByParent("role-member", roleId, actor); }

    private void flattenDepartments(JsonNode nodes, String accountCode, String accountName, String parentId, List<JsonNode> target) {
        if (nodes == null || !nodes.isArray()) return;
        for (JsonNode node : nodes) {
            ObjectNode item = jsons.object(node);
            item.put("accountSetCode", accountCode);
            item.put("accountSetName", accountName);
            if (parentId != null) item.put("parentId", parentId);
            target.add(item);
            flattenDepartments(node.path("children"), accountCode, accountName, item.path("id").asText(), target);
        }
    }

    private ApiEnvelope<JsonNode> changeDepartment(String accountId, String departmentId, String parentId, JsonNode body, boolean delete, Actor actor) {
        JsonNode account = store.get("account-set", accountId, actor);
        if (account == null) throw ApiException.notFound("组织或账套不存在");
        ObjectNode accountCopy = jsons.object(account);
        ArrayNode departments = jsons.array(account.path("departments"));
        String newId = body == null ? departmentId : jsons.text(body, "id", java.util.UUID.randomUUID().toString());
        ObjectNode result = body == null ? jsons.mapper().createObjectNode() : withId(body, newId);
        boolean updated;
        if (departmentId == null && parentId == null && !delete) { departments.add(result); updated = true; }
        else if (departmentId == null && parentId != null && !delete) updated = appendDepartmentChild(departments, parentId, result);
        else updated = mutateDepartment(departments, departmentId, result, delete);
        if (!updated) {
            throw ApiException.notFound("部门不存在");
        }
        accountCopy.set("departments", departments);
        store.save("account-set", accountId, null, 0, accountCopy, actor);
        return ApiEnvelope.ok(result);
    }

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
            if (mutateDepartment(children, targetId, value, delete)) {
                ((ObjectNode) current).set("children", children); return true;
            }
        }
        return false;
    }
}
