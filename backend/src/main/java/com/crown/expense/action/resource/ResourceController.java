/**
 * HTTP 请求入口：接收并校验请求参数，委托流程层处理后返回结果。
 */
package com.crown.expense.action.resource;

import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.process.resource.ResourceProcess;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ResourceController {
    private final ResourceProcess process;
    private final ActorProvider actors;

    public ResourceController(ResourceProcess process, ActorProvider actors) {
        this.process = process;
        this.actors = actors;
    }

    @GetMapping("/settings/staff")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<List<JsonNode>> staff(HttpServletRequest request) { return ApiEnvelope.ok(process.list("staff", actors.current(request))); }

    @PostMapping("/settings/staff/sync")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<Map<String, Object>> syncStaff(HttpServletRequest request) {
        return ApiEnvelope.ok(process.syncStaff(actors.current(request)));
    }

    @PostMapping("/settings/staff")
    /** 创建或保存数据；关键参数：body、request。 */
    public ApiEnvelope<?> createStaff(@RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(process.createStaff(body, actors.current(request)));
    }

    @PutMapping("/settings/staff/{id}")
    /** 更新数据；关键参数：id、body、request。 */
    public ApiEnvelope<JsonNode> updateStaff(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(process.save("staff", process.withId(body, id), actors.current(request)));
    }

    @DeleteMapping("/settings/staff/{id}")
    /** 删除数据；关键参数：id、request。 */
    public ApiEnvelope<Void> deleteStaff(@PathVariable String id, HttpServletRequest request) {
        process.delete("staff", id, actors.current(request)); return ApiEnvelope.ok(null);
    }

    @GetMapping("/settings/roles")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<List<JsonNode>> roles(HttpServletRequest request) {
        return ApiEnvelope.ok(process.roles(actors.current(request)));
    }

    @PostMapping("/settings/roles")
    /** 创建或保存数据；关键参数：body、request。 */
    public ApiEnvelope<JsonNode> createRole(@RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(process.save("role", body, actors.current(request))); }

    @PutMapping("/settings/roles/{id}")
    /** 更新数据；关键参数：id、body、request。 */
    public ApiEnvelope<JsonNode> updateRole(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(process.save("role", process.withId(body, id), actors.current(request))); }

    @DeleteMapping("/settings/roles/{id}")
    /** 删除数据；关键参数：id、request。 */
    public ApiEnvelope<Void> deleteRole(@PathVariable String id, HttpServletRequest request) {
        process.deleteRole(id, actors.current(request)); return ApiEnvelope.ok(null);
    }

    @GetMapping("/settings/roles/{id}/members")
    /** 执行业务处理；关键参数：id、request。 */
    public ApiEnvelope<List<JsonNode>> roleMembers(@PathVariable String id, HttpServletRequest request) { return ApiEnvelope.ok(process.roleMembers(id, actors.current(request))); }

    @PostMapping("/settings/roles/{id}/members")
    /** 执行业务处理；关键参数：id、body、request。 */
    public ApiEnvelope<?> assignMembers(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(process.assignMembers(id, body, actors.current(request)));
    }

    @PutMapping("/settings/roles/{roleId}/members/{memberId}")
    public ApiEnvelope<JsonNode> updateMember(@PathVariable String roleId, @PathVariable String memberId,
                                               @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(process.updateMember(roleId, memberId, body, actors.current(request)));
    }

    @DeleteMapping("/settings/roles/{roleId}/members/{memberId}")
    /** 删除数据；关键参数：roleId、memberId、request。 */
    public ApiEnvelope<Void> removeMember(@PathVariable String roleId, @PathVariable String memberId, HttpServletRequest request) {
        process.delete("role-member", roleId + ":" + memberId, actors.current(request)); return ApiEnvelope.ok(null);
    }

    @PostMapping("/settings/roles/{id}/members/bulk-delete")
    /** 删除数据；关键参数：id、body、request。 */
    public ApiEnvelope<Void> removeMembers(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        process.removeMembers(id, body, actors.current(request));
        return ApiEnvelope.ok(null);
    }

    @GetMapping("/settings/accounts")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<List<JsonNode>> accounts(HttpServletRequest request) { return ApiEnvelope.ok(process.list("account-set", actors.current(request))); }

    @PostMapping("/settings/accounts")
    /** 创建或保存数据；关键参数：body、request。 */
    public ApiEnvelope<JsonNode> createAccount(@RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(process.save("account-set", body, actors.current(request))); }

    @PutMapping("/settings/accounts/{id}")
    /** 更新数据；关键参数：id、body、request。 */
    public ApiEnvelope<JsonNode> updateAccount(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(process.save("account-set", process.withId(body, id), actors.current(request))); }

    @DeleteMapping("/settings/accounts/{id}")
    /** 删除数据；关键参数：id、request。 */
    public ApiEnvelope<Void> deleteAccount(@PathVariable String id, HttpServletRequest request) { process.delete("account-set", id, actors.current(request)); return ApiEnvelope.ok(null); }

    @PostMapping("/settings/accounts/{accountId}/departments")
    /** 创建或保存数据；关键参数：accountId、body、request。 */
    public ApiEnvelope<JsonNode> addDepartment(@PathVariable String accountId, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(process.changeDepartment(accountId, null, null, body, false, actors.current(request)));
    }

    @PostMapping("/settings/accounts/{accountId}/departments/{parentId}/children")
    /** 创建或保存数据；关键参数：accountId、parentId、body、request。 */
    public ApiEnvelope<JsonNode> addChildDepartment(@PathVariable String accountId, @PathVariable String parentId, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(process.changeDepartment(accountId, null, parentId, body, false, actors.current(request)));
    }

    @PutMapping("/settings/accounts/{accountId}/departments/{departmentId}")
    /** 更新数据；关键参数：accountId、departmentId、body、request。 */
    public ApiEnvelope<JsonNode> updateDepartment(@PathVariable String accountId, @PathVariable String departmentId, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(process.changeDepartment(accountId, departmentId, null, body, false, actors.current(request)));
    }

    @DeleteMapping("/settings/accounts/{accountId}/departments/{departmentId}")
    /** 删除数据；关键参数：accountId、departmentId、request。 */
    public ApiEnvelope<JsonNode> deleteDepartment(@PathVariable String accountId, @PathVariable String departmentId, HttpServletRequest request) {
        return ApiEnvelope.ok(process.changeDepartment(accountId, departmentId, null, null, true, actors.current(request)));
    }

    @GetMapping("/settings/organization-tree")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<List<JsonNode>> organizationTree(HttpServletRequest request) { return accounts(request); }

    @PostMapping("/settings/organization-tree/sync")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<Map<String, Object>> syncOrganizationTree(HttpServletRequest request) {
        return ApiEnvelope.ok(process.syncOrganizationTree(actors.current(request)));
    }

    @GetMapping("/directory/departments")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<List<JsonNode>> departments(HttpServletRequest request) {
        return ApiEnvelope.ok(process.departments(actors.current(request)));
    }

    @GetMapping("/settings/suppliers")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<List<JsonNode>> suppliers(HttpServletRequest request) { return ApiEnvelope.ok(process.list("supplier", actors.current(request))); }

    @PostMapping("/settings/suppliers")
    /** 创建或保存数据；关键参数：body、request。 */
    public ApiEnvelope<JsonNode> createSupplier(@RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(process.save("supplier", body, actors.current(request))); }

    @PutMapping("/settings/suppliers/{id}")
    /** 更新数据；关键参数：id、body、request。 */
    public ApiEnvelope<JsonNode> updateSupplier(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(process.save("supplier", process.withId(body, id), actors.current(request))); }

    @DeleteMapping("/settings/suppliers/{id}")
    /** 删除数据；关键参数：id、request。 */
    public ApiEnvelope<Void> deleteSupplier(@PathVariable String id, HttpServletRequest request) {
        process.delete("supplier", id, actors.current(request)); return ApiEnvelope.ok(null);
    }

    @GetMapping("/settings/projects")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<List<JsonNode>> managedProjects(HttpServletRequest request) { return ApiEnvelope.ok(process.list("managed-project", actors.current(request))); }

    @PostMapping("/settings/projects")
    /** 创建或保存数据；关键参数：body、request。 */
    public ApiEnvelope<JsonNode> createManagedProject(@RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(process.save("managed-project", body, actors.current(request))); }

    @PutMapping("/settings/projects/{id}")
    /** 更新数据；关键参数：id、body、request。 */
    public ApiEnvelope<JsonNode> updateManagedProject(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(process.save("managed-project", process.withId(body, id), actors.current(request))); }

    @DeleteMapping("/settings/projects/{id}")
    /** 删除数据；关键参数：id、request。 */
    public ApiEnvelope<Void> deleteManagedProject(@PathVariable String id, HttpServletRequest request) {
        process.delete("managed-project", id, actors.current(request)); return ApiEnvelope.ok(null);
    }

}
