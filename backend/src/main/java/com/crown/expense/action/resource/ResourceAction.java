/**
 * 部门、人员、角色等基础资料 HTTP 请求入口。
 */
package com.crown.expense.action.resource;

import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.common.PageResult;
import com.crown.expense.service.resource.management.ResourceManagementService;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ResourceAction {
    @Autowired
    private ResourceManagementService resourceService;
    @Autowired
    private ActorProvider actors;

//    @GetMapping("/settings/staff")
//    /** 执行业务处理；关键参数：request。 */
//    public ApiEnvelope<?> staff(@RequestParam(required = false) Integer pageNum, @RequestParam(required = false) Integer pageSize,
//                                @RequestParam(required = false) String keyword, HttpServletRequest request) {
//        return listResponse("staff", pageNum, pageSize, keyword, null, null, request);
//    }
//
//    @PostMapping("/settings/staff/sync")
//    /** 执行业务处理；关键参数：request。 */
//    public ApiEnvelope<Map<String, Object>> syncStaff(HttpServletRequest request) {
//        return ApiEnvelope.ok(resourceService.syncStaff(actors.current(request)));
//    }
//
//    @PostMapping("/settings/staff")
//    /** 创建或保存数据；关键参数：body、request。 */
//    public ApiEnvelope<?> createStaff(@RequestBody JsonNode body, HttpServletRequest request) {
//        return ApiEnvelope.ok(resourceService.createStaff(body, actors.current(request)));
//    }
//
//    @PutMapping("/settings/staff/{id}")
//    /** 更新数据；关键参数：id、body、request。 */
//    public ApiEnvelope<JsonNode> updateStaff(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
//        return ApiEnvelope.ok(resourceService.save("staff", resourceService.withId(body, id), actors.current(request)));
//    }
//
//    @DeleteMapping("/settings/staff/{id}")
//    /** 删除数据；关键参数：id、request。 */
//    public ApiEnvelope<Void> deleteStaff(@PathVariable String id, HttpServletRequest request) {
//        resourceService.delete("staff", id, actors.current(request)); return ApiEnvelope.ok(null);
//    }
//
//    @GetMapping("/settings/roles")
//    /** 执行业务处理；关键参数：request。 */
//    public ApiEnvelope<?> roles(@RequestParam(required = false) Integer pageNum, @RequestParam(required = false) Integer pageSize,
//                                @RequestParam(required = false) String keyword, @RequestParam(required = false) String status, HttpServletRequest request) {
//        var actor = actors.current(request);
//        if (pageNum == null && pageSize == null) return ApiEnvelope.ok(resourceService.roles(actor));
//        return ApiEnvelope.ok(resourceService.pageRoles(pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize, keyword, status, actor));
//    }
//
//    @PostMapping("/settings/roles")
//    /** 创建或保存数据；关键参数：body、request。 */
//    public ApiEnvelope<JsonNode> createRole(@RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(resourceService.save("role", body, actors.current(request))); }
//
//    @PutMapping("/settings/roles/{id}")
//    /** 更新数据；关键参数：id、body、request。 */
//    public ApiEnvelope<JsonNode> updateRole(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(resourceService.save("role", resourceService.withId(body, id), actors.current(request))); }
//
//    @DeleteMapping("/settings/roles/{id}")
//    /** 删除数据；关键参数：id、request。 */
//    public ApiEnvelope<Void> deleteRole(@PathVariable String id, HttpServletRequest request) {
//        resourceService.deleteRole(id, actors.current(request)); return ApiEnvelope.ok(null);
//    }
//
//    @GetMapping("/settings/roles/{id}/members")
//    /** 执行业务处理；关键参数：id、request。 */
//    public ApiEnvelope<List<JsonNode>> roleMembers(@PathVariable String id, HttpServletRequest request) { return ApiEnvelope.ok(resourceService.roleMembers(id, actors.current(request))); }
//
//    @PostMapping("/settings/roles/{id}/members")
//    /** 执行业务处理；关键参数：id、body、request。 */
//    public ApiEnvelope<?> assignMembers(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
//        return ApiEnvelope.ok(resourceService.assignMembers(id, body, actors.current(request)));
//    }
//
//    @PutMapping("/settings/roles/{roleId}/members/{memberId}")
//    public ApiEnvelope<JsonNode> updateMember(@PathVariable String roleId, @PathVariable String memberId,
//                                               @RequestBody JsonNode body, HttpServletRequest request) {
//        return ApiEnvelope.ok(resourceService.updateMember(roleId, memberId, body, actors.current(request)));
//    }
//
//    @DeleteMapping("/settings/roles/{roleId}/members/{memberId}")
//    /** 删除数据；关键参数：roleId、memberId、request。 */
//    public ApiEnvelope<Void> removeMember(@PathVariable String roleId, @PathVariable String memberId, HttpServletRequest request) {
//        resourceService.delete("role-member", roleId + ":" + memberId, actors.current(request)); return ApiEnvelope.ok(null);
//    }
//
//    @PostMapping("/settings/roles/{id}/members/bulk-delete")
//    /** 删除数据；关键参数：id、body、request。 */
//    public ApiEnvelope<Void> removeMembers(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
//        resourceService.removeMembers(id, body, actors.current(request));
//        return ApiEnvelope.ok(null);
//    }
//
//    @GetMapping("/settings/accounts")
//    /** 执行业务处理；关键参数：request。 */
//    public ApiEnvelope<List<JsonNode>> accounts(HttpServletRequest request) { return ApiEnvelope.ok(resourceService.list("account-set", actors.current(request))); }
//
//    @PostMapping("/settings/accounts")
//    /** 创建或保存数据；关键参数：body、request。 */
//    public ApiEnvelope<JsonNode> createAccount(@RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(resourceService.save("account-set", body, actors.current(request))); }
//
//    @PutMapping("/settings/accounts/{id}")
//    /** 更新数据；关键参数：id、body、request。 */
//    public ApiEnvelope<JsonNode> updateAccount(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(resourceService.save("account-set", resourceService.withId(body, id), actors.current(request))); }
//
//    @DeleteMapping("/settings/accounts/{id}")
//    /** 删除数据；关键参数：id、request。 */
//    public ApiEnvelope<Void> deleteAccount(@PathVariable String id, HttpServletRequest request) { resourceService.delete("account-set", id, actors.current(request)); return ApiEnvelope.ok(null); }
//
//    @PostMapping("/settings/accounts/{accountId}/departments")
//    /** 创建或保存数据；关键参数：accountId、body、request。 */
//    public ApiEnvelope<JsonNode> addDepartment(@PathVariable String accountId, @RequestBody JsonNode body, HttpServletRequest request) {
//        return ApiEnvelope.ok(resourceService.changeDepartment(accountId, null, null, body, false, actors.current(request)));
//    }
//
//    @PostMapping("/settings/accounts/{accountId}/departments/{parentId}/children")
//    /** 创建或保存数据；关键参数：accountId、parentId、body、request。 */
//    public ApiEnvelope<JsonNode> addChildDepartment(@PathVariable String accountId, @PathVariable String parentId, @RequestBody JsonNode body, HttpServletRequest request) {
//        return ApiEnvelope.ok(resourceService.changeDepartment(accountId, null, parentId, body, false, actors.current(request)));
//    }
//
//    @PutMapping("/settings/accounts/{accountId}/departments/{departmentId}")
//    /** 更新数据；关键参数：accountId、departmentId、body、request。 */
//    public ApiEnvelope<JsonNode> updateDepartment(@PathVariable String accountId, @PathVariable String departmentId, @RequestBody JsonNode body, HttpServletRequest request) {
//        return ApiEnvelope.ok(resourceService.changeDepartment(accountId, departmentId, null, body, false, actors.current(request)));
//    }
//
//    @DeleteMapping("/settings/accounts/{accountId}/departments/{departmentId}")
//    /** 删除数据；关键参数：accountId、departmentId、request。 */
//    public ApiEnvelope<JsonNode> deleteDepartment(@PathVariable String accountId, @PathVariable String departmentId, HttpServletRequest request) {
//        return ApiEnvelope.ok(resourceService.changeDepartment(accountId, departmentId, null, null, true, actors.current(request)));
//    }
//
//    @GetMapping("/settings/organization-tree")
//    /** 执行业务处理；关键参数：request。 */
//    public ApiEnvelope<List<JsonNode>> organizatxionTree(HttpServletRequest request) { return accounts(request); }
//
//    @PostMapping("/settings/organization-tree/sync")
//    /** 执行业务处理；关键参数：request。 */
//    public ApiEnvelope<Map<String, Object>> syncOrganizationTree(HttpServletRequest request) {
//        return ApiEnvelope.ok(resourceService.syncOrganizationTree(actors.current(request)));
//    }
//
//    @GetMapping("/directory/departments")
//    /** 执行业务处理；关键参数：request。 */
//    public ApiEnvelope<List<JsonNode>> departments(HttpServletRequest request) {
//        return ApiEnvelope.ok(resourceService.departments(actors.current(request)));
//    }
//
//    @GetMapping("/settings/suppliers")
//    /** 执行业务处理；关键参数：request。 */
//    public ApiEnvelope<?> suppliers(@RequestParam(required = false) Integer pageNum, @RequestParam(required = false) Integer pageSize,
//                                    @RequestParam(required = false) String keyword, @RequestParam(required = false) String status, HttpServletRequest request) {
//        return listResponse("supplier", pageNum, pageSize, keyword, status, null, request);
//    }
//
//    @PostMapping("/settings/suppliers")
//    /** 创建或保存数据；关键参数：body、request。 */
//    public ApiEnvelope<JsonNode> createSupplier(@RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(resourceService.save("supplier", body, actors.current(request))); }
//
//    @PutMapping("/settings/suppliers/{id}")
//    /** 更新数据；关键参数：id、body、request。 */
//    public ApiEnvelope<JsonNode> updateSupplier(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(resourceService.save("supplier", resourceService.withId(body, id), actors.current(request))); }
//
//    @DeleteMapping("/settings/suppliers/{id}")
//    /** 删除数据；关键参数：id、request。 */
//    public ApiEnvelope<Void> deleteSupplier(@PathVariable String id, HttpServletRequest request) {
//        resourceService.delete("supplier", id, actors.current(request)); return ApiEnvelope.ok(null);
//    }
//
//    @GetMapping("/settings/projects")
//    /** 执行业务处理；关键参数：request。 */
//    public ApiEnvelope<?> managedProjects(@RequestParam(required = false) Integer pageNum, @RequestParam(required = false) Integer pageSize,
//                                          @RequestParam(required = false) String keyword, @RequestParam(required = false) String status,
//                                          @RequestParam(required = false) String department, HttpServletRequest request) {
//        return listResponse("managed-project", pageNum, pageSize, keyword, status, department, request);
//    }
//
//    @PostMapping("/settings/projects")
//    /** 创建或保存数据；关键参数：body、request。 */
//    public ApiEnvelope<JsonNode> createManagedProject(@RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(resourceService.save("managed-project", body, actors.current(request))); }
//
//    @PutMapping("/settings/projects/{id}")
//    /** 更新数据；关键参数：id、body、request。 */
//    public ApiEnvelope<JsonNode> updateManagedProject(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) { return ApiEnvelope.ok(resourceService.save("managed-project", resourceService.withId(body, id), actors.current(request))); }
//
//    @DeleteMapping("/settings/projects/{id}")
//    /** 删除数据；关键参数：id、request。 */
//    public ApiEnvelope<Void> deleteManagedProject(@PathVariable String id, HttpServletRequest request) {
//        resourceService.delete("managed-project", id, actors.current(request)); return ApiEnvelope.ok(null);
//    }

    private ApiEnvelope<?> listResponse(String type, Integer pageNum, Integer pageSize, String keyword, String status, String department, HttpServletRequest request) {
        var actor = actors.current(request);
        if (pageNum == null && pageSize == null) return ApiEnvelope.ok(resourceService.list(type, actor));
        return ApiEnvelope.ok(resourceService.page(type, pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize, keyword, status, department, actor));
    }

}
