/**
 * 账套与部门组织架构 HTTP 请求入口。
 */
package com.crown.expense.action.resource;

import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.pojo.resource.AccountSet;
import com.crown.expense.pojo.resource.Department;
import com.crown.expense.security.ActorProvider;
import com.crown.expense.service.resource.AccountSetService;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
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

    @GetMapping("/settings/organization-tree")
    /** 组织架构树：根节点 + 账套（含部门树）。 */
    public ApiEnvelope<Map<String, Object>> organizationTree(HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.organizationTree(actors.current(request)));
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

    @PutMapping("/settings/departments/{id}/fee-category")
    public ApiEnvelope<Department> updateDepartmentFeeCategory(@PathVariable String id,
            @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.updateDepartmentFeeCategory(id,
                body.path("category").asText(""), actors.current(request)));
    }

    @GetMapping("/settings/accounts/{accountSetCode}/payment-methods")
    public ApiEnvelope<List<Map<String, Object>>> paymentMethods(@PathVariable String accountSetCode,
                                                                  HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.paymentMethods(accountSetCode, actors.current(request)));
    }

    @PostMapping("/settings/accounts/{accountSetCode}/payment-methods")
    public ApiEnvelope<Map<String, Object>> createPaymentMethod(@PathVariable String accountSetCode,
                                                                 @RequestBody JsonNode body,
                                                                 HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.createPaymentMethod(accountSetCode,
                body.path("subjectCode").asText(""), body.path("paymentChannelName").asText(""),
                body.path("auxiliaryAccount").asText(""),
                actors.current(request)));
    }

    @PutMapping("/settings/accounts/{accountSetCode}/payment-methods/{paymentMethodId}")
    public ApiEnvelope<Map<String, Object>> updatePaymentMethod(@PathVariable String accountSetCode,
                                                                 @PathVariable String paymentMethodId,
                                                                 @RequestBody JsonNode body,
                                                                 HttpServletRequest request) {
        return ApiEnvelope.ok(accountSets.updatePaymentMethod(accountSetCode, paymentMethodId,
                body.path("subjectCode").asText(""), body.path("paymentChannelName").asText(""),
                body.path("auxiliaryAccount").asText(""),
                actors.current(request)));
    }

    @DeleteMapping("/settings/accounts/{accountSetCode}/payment-methods/{paymentMethodId}")
    public ApiEnvelope<Void> deletePaymentMethod(@PathVariable String accountSetCode,
                                                  @PathVariable String paymentMethodId,
                                                  HttpServletRequest request) {
        accountSets.deletePaymentMethod(accountSetCode, paymentMethodId, actors.current(request));
        return ApiEnvelope.ok(null);
    }
}
