/**
 * 员工基础资料 HTTP 请求入口。
 */
package com.crown.expense.action.resource;

import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.pojo.resource.Staff;
import com.crown.expense.security.ActorProvider;
import com.crown.expense.service.resource.StaffService;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class StaffAction {
    @Autowired
    private StaffService staffService;
    @Autowired
    private ActorProvider actors;

    @GetMapping("/settings/staff")
    /** 查询员工列表；支持分页和关键字、状态、部门过滤。 */
    public ApiEnvelope<?> staff(@RequestParam(required = false) Integer pageNum, @RequestParam(required = false) Integer pageSize,
                                @RequestParam(required = false) String keyword, @RequestParam(required = false) String status,
                                @RequestParam(required = false) String department, @RequestParam(required = false) String accountSetCode,
                                @RequestParam(required = false) String departmentIds, @RequestParam(required = false) String departmentNames,
                                HttpServletRequest request) {
        var actor = actors.current(request);
        return ApiEnvelope.ok(staffService.page(pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize, keyword, status, department,
                accountSetCode, splitValues(departmentIds), splitValues(departmentNames), actor));
    }

    @GetMapping("/settings/staff/options")
    public ApiEnvelope<?> staffOptions(HttpServletRequest request) { return ApiEnvelope.ok(staffService.list(actors.current(request))); }

    @GetMapping("/settings/staff/current")
    /** 查询当前登录用户关联的员工档案。 */
    public ApiEnvelope<Staff> currentStaff(HttpServletRequest request) {
        return ApiEnvelope.ok(staffService.getCurrent(actors.current(request)));
    }

    @PostMapping("/settings/staff/sync")
    /** 同步员工数据。 */
    public ApiEnvelope<Map<String, Object>> syncStaff(HttpServletRequest request) {
        return ApiEnvelope.ok(staffService.sync(actors.current(request)));
    }

    @PutMapping("/settings/staff")
    /** 全量更新员工数据；body 为 {rows:[...]}。 */
    public ApiEnvelope<?> updateAllStaff(@RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(staffService.updateAll(body, actors.current(request)));
    }

    private java.util.List<String> splitValues(String value) {
        if (value == null || value.isBlank()) return java.util.List.of();
        return java.util.Arrays.stream(value.split(",")).map(String::trim).filter(item -> !item.isEmpty()).toList();
    }
}
