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
import org.springframework.web.bind.annotation.GetMapping;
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

    @PutMapping("/settings/organization-tree")
    /** 全量更新组织架构（账套 + 部门树）。 */
    public ApiEnvelope<List<AccountSet>> updateOrganizationTree(@RequestBody List<AccountSet> body, HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.updateOrganizationTree(body, actors.current(request)));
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

    @GetMapping("/directory/application-options")
    public ApiEnvelope<Map<String, Object>> applicationDirectory(HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.applicationDirectory(actors.current(request)));
    }

    @GetMapping("/directory/departments")
    /** 查询全部部门扁平列表（含所属账套）。 */
    public ApiEnvelope<List<Department>> departments(HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.departments(actors.current(request)));
    }
}
