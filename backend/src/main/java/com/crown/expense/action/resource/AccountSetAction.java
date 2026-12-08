/**
 * 账套与部门组织架构 HTTP 请求入口。
 */
package com.crown.expense.action.resource;

import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.pojo.resource.AccountSet;
import com.crown.expense.pojo.resource.Department;
import com.crown.expense.security.ActorProvider;
import com.crown.expense.service.resource.AccountSetService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class AccountSetAction {
    @Autowired
    private AccountSetService accountSets;
    @Autowired
    private ActorProvider actors;

    @GetMapping("/settings/accounts")
    /** 查询账套列表，department 字段为部门树。 */
    public ApiEnvelope<List<AccountSet>> accounts(HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.list(actors.current(request)));
    }

    @PostMapping("/settings/accounts")
    /** 创建账套；body 可携带 departments 一并写入。 */
    public ApiEnvelope<AccountSet> createAccount(@RequestBody AccountSet body, HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.save(null, body, actors.current(request)));
    }

    @PutMapping("/settings/accounts/{id}")
    /** 更新账套；body 携带 departments 时整体重建部门树。 */
    public ApiEnvelope<AccountSet> updateAccount(@PathVariable String id, @RequestBody AccountSet body, HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.save(id, body, actors.current(request)));
    }

    @DeleteMapping("/settings/accounts/{id}")
    /** 删除账套及其全部部门。 */
    public ApiEnvelope<Void> deleteAccount(@PathVariable String id, HttpServletRequest request) {
        accountSets.delete(id, actors.current(request));
        return ApiEnvelope.ok(null);
    }

    @PostMapping("/settings/accounts/{accountId}/departments")
    /** 新增一级部门。 */
    public ApiEnvelope<Department> addDepartment(@PathVariable String accountId, @RequestBody Department body, HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.changeDepartment(accountId, null, null, body, false, actors.current(request)));
    }

    @PostMapping("/settings/accounts/{accountId}/departments/{parentId}/children")
    /** 在指定部门下新增子部门。 */
    public ApiEnvelope<Department> addChildDepartment(@PathVariable String accountId, @PathVariable String parentId, @RequestBody Department body, HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.changeDepartment(accountId, null, parentId, body, false, actors.current(request)));
    }

    @PutMapping("/settings/accounts/{accountId}/departments/{departmentId}")
    /** 更新部门信息。 */
    public ApiEnvelope<Department> updateDepartment(@PathVariable String accountId, @PathVariable String departmentId, @RequestBody Department body, HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.changeDepartment(accountId, departmentId, null, body, false, actors.current(request)));
    }

    @DeleteMapping("/settings/accounts/{accountId}/departments/{departmentId}")
    /** 删除部门及其下级部门。 */
    public ApiEnvelope<Department> deleteDepartment(@PathVariable String accountId, @PathVariable String departmentId, HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.changeDepartment(accountId, departmentId, null, null, true, actors.current(request)));
    }

    @GetMapping("/settings/organization-tree")
    /** 组织架构树，与账套列表返回一致。 */
    public ApiEnvelope<List<AccountSet>> organizationTree(HttpServletRequest request) {
        return accounts(request);
    }

    @PostMapping("/settings/organization-tree/sync")
    /** 同步组织架构统计信息。 */
    public ApiEnvelope<Map<String, Object>> syncOrganizationTree(HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.syncOrganizationTree(actors.current(request)));
    }

    @GetMapping("/directory/departments")
    /** 查询全部部门扁平列表（含所属账套）。 */
    public ApiEnvelope<List<Department>> departments(HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.departments(actors.current(request)));
    }
}
