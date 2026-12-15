/**
 * 角色与角色成员 HTTP 请求入口。
 */
package com.crown.expense.action.resource;

import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.common.ApiException;
import com.crown.expense.pojo.resource.Role;
import com.crown.expense.pojo.resource.RoleMember;
import com.crown.expense.security.ActorProvider;
import com.crown.expense.service.resource.RoleService;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class RoleAction {
    @Autowired
    private RoleService roleService;
    @Autowired
    private ActorProvider actors;
    @Value("${app.auth.allow-development-headers:false}")
    private boolean developmentHeaders;

    @GetMapping("/settings/roles")
    /** 查询角色列表；支持分页和关键字、状态过滤，返回值附带成员。 */
    public ApiEnvelope<?> roles(@RequestParam(required = false) Integer pageNum, @RequestParam(required = false) Integer pageSize,
                                @RequestParam(required = false) String keyword, @RequestParam(required = false) String status,
                                HttpServletRequest request) {
        var actor = actors.current(request);
        return ApiEnvelope.ok(roleService.page(pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize, keyword, status, actor));
    }

    @GetMapping("/settings/roles/options")
    public ApiEnvelope<?> roleOptions(HttpServletRequest request) { return ApiEnvelope.ok(roleService.options(actors.current(request))); }

    @GetMapping("/settings/roles/with-members")
    /** 查询全部角色及其成员；仅本地开发 profile 允许，供本地身份切换使用。 */
    public ApiEnvelope<List<Role>> rolesWithMembers(HttpServletRequest request) {
        if (!developmentHeaders) throw ApiException.notFound("仅本地开发环境可用");
        return ApiEnvelope.ok(roleService.list(actors.current(request)));
    }

    @PostMapping("/settings/roles")
    /** 新增角色；关键参数：body、request。 */
    public ApiEnvelope<Role> createRole(@RequestBody Role body, HttpServletRequest request) {
        return ApiEnvelope.ok(roleService.save(null, body, actors.current(request)));
    }

    @PutMapping("/settings/roles/{id}")
    /** 更新角色；关键参数：id、body、request。 */
    public ApiEnvelope<Role> updateRole(@PathVariable String id, @RequestBody Role body, HttpServletRequest request) {
        return ApiEnvelope.ok(roleService.save(id, body, actors.current(request)));
    }

    @DeleteMapping("/settings/roles/{id}")
    /** 删除角色及其成员；关键参数：id、request。 */
    public ApiEnvelope<Void> deleteRole(@PathVariable String id, HttpServletRequest request) {
        roleService.delete(id, actors.current(request));
        return ApiEnvelope.ok(null);
    }

    @GetMapping("/settings/roles/{id}/members")
    /** 分页查询角色成员；支持姓名、手机号、部门、证件信息关键字。 */
    public ApiEnvelope<?> roleMembers(@PathVariable String id, @RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize, @RequestParam(required = false) String keyword, HttpServletRequest request) {
        return ApiEnvelope.ok(roleService.pageMembers(id, pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize, keyword, actors.current(request)));
    }

    @GetMapping("/settings/roles/{id}/members/ids")
    public ApiEnvelope<List<String>> roleMemberIds(@PathVariable String id, HttpServletRequest request) {
        return ApiEnvelope.ok(roleService.memberUserIds(id, actors.current(request)));
    }

    @PostMapping("/settings/roles/{id}/members")
    /** 批量分配成员；body 携带 userIds 与 scope。 */
    public ApiEnvelope<List<RoleMember>> assignMembers(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(roleService.assignMembers(id, body, actors.current(request)));
    }

    @PutMapping("/settings/roles/{roleId}/members/{memberId}")
    /** 更新成员管理范围；body 携带 scope。 */
    public ApiEnvelope<RoleMember> updateMember(@PathVariable String roleId, @PathVariable String memberId,
                                                @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(roleService.updateMember(roleId, memberId, body, actors.current(request)));
    }

    @DeleteMapping("/settings/roles/{roleId}/members/{memberId}")
    /** 移除单个成员；关键参数：roleId、memberId、request。 */
    public ApiEnvelope<Void> removeMember(@PathVariable String roleId, @PathVariable String memberId, HttpServletRequest request) {
        roleService.removeMember(roleId, memberId, actors.current(request));
        return ApiEnvelope.ok(null);
    }

    @PostMapping("/settings/roles/{id}/members/bulk-delete")
    /** 批量移除成员；body 携带 memberIds。 */
    public ApiEnvelope<Void> removeMembers(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        roleService.removeMembers(id, body, actors.current(request));
        return ApiEnvelope.ok(null);
    }
}
