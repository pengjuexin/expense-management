/**
 * 审批角色/岗位解析：审批任务不再绑定到具体某个人，而是在查询、展示和操作时按角色成员动态解析。
 */
package com.crown.expense.service.approval;

import com.crown.expense.pojo.approval.ApprovalStep;
import com.crown.expense.pojo.resource.Role;
import com.crown.expense.pojo.resource.RoleMember;
import com.crown.expense.security.Actor;
import com.crown.expense.service.resource.RoleService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class ApprovalRoleResolver {
    private final RoleService roleService;

    public ApprovalRoleResolver(RoleService roleService) {
        this.roleService = roleService;
    }

    /** 读取组织下全部角色及成员，作为本次动态解析的快照。 */
    public List<Role> roles(Actor actor) {
        return roleService.list(actor);
    }

    /** 离职或停用的成员不参与审批。 */
    public boolean isActiveMember(RoleMember member) {
        if (member == null) return false;
        String status = member.getStatus();
        if (status == null || status.isBlank()) return true;
        String trimmed = status.trim();
        String normalized = trimmed.toLowerCase();
        return !("0".equals(normalized) || "离职".equals(trimmed)
                || "inactive".equals(normalized) || "disabled".equals(normalized));
    }

    /** 配置中的角色标识、名称或编码是否与角色匹配。 */
    public boolean matches(Role role, String value) {
        if (role == null || value == null || value.isBlank()) return false;
        String target = value.trim();
        return target.equals(role.getId()) || target.equals(role.getName()) || target.equals(role.getCode());
    }

    /** 按角色标识/名称/编码查找启用中的角色（保留配置顺序）。 */
    public List<Role> matchingRoles(List<Role> roles, String... keys) {
        List<Role> result = new ArrayList<>();
        if (roles == null) return result;
        for (Role role : roles) {
            if (Boolean.FALSE.equals(role.getEnabled())) continue;
            for (String key : keys) {
                if (matches(role, key)) {
                    result.add(role);
                    break;
                }
            }
        }
        return result;
    }

    /** 按角色标识/名称/编码查找第一个启用中的角色。 */
    public Role primaryRole(List<Role> roles, String... keys) {
        List<Role> matched = matchingRoles(roles, keys);
        return matched.isEmpty() ? null : matched.get(0);
    }

    /** 角色下的在职成员。 */
    public List<RoleMember> activeMembers(Role role) {
        List<RoleMember> result = new ArrayList<>();
        if (role == null || Boolean.FALSE.equals(role.getEnabled()) || role.getMembers() == null) return result;
        for (RoleMember member : role.getMembers()) {
            if (isActiveMember(member)) result.add(member);
        }
        return result;
    }

    /** 匹配多个角色并按成员身份去重后的在职成员。 */
    public List<RoleMember> activeMembersForRoles(List<Role> roles, String... keys) {
        Map<String, RoleMember> byIdentity = new LinkedHashMap<>();
        for (Role role : matchingRoles(roles, keys)) {
            for (RoleMember member : activeMembers(role)) {
                String identity = memberIdentity(member);
                if (identity != null) byIdentity.putIfAbsent(identity, member);
            }
        }
        return new ArrayList<>(byIdentity.values());
    }

    /** 成员可用于匹配操作者的身份标识。 */
    public String memberIdentity(RoleMember member) {
        if (member == null) return null;
        for (String value : new String[]{member.getUserId(), member.getMemberId(), member.getStaffId()}) {
            if (value != null && !value.isBlank()) return value.trim();
        }
        return null;
    }

    /** 成员展示姓名，缺失时退回身份标识。 */
    public String memberName(RoleMember member) {
        if (member == null) return null;
        String name = member.getName();
        if (name != null && !name.isBlank()) return name;
        return memberIdentity(member);
    }

    /** 动态查询配置角色对应的全部在职候选人姓名。 */
    public List<String> candidateNames(List<Role> roles, String... keys) {
        List<String> names = new ArrayList<>();
        for (RoleMember member : activeMembersForRoles(roles, keys)) {
            String name = memberName(member);
            if (name != null && !names.contains(name)) names.add(name);
        }
        return names;
    }

    /** 流程步骤配置角色对应的全部在职候选人姓名（会签节点汇总各配置角色）。 */
    public List<String> candidateNamesForStep(List<Role> roles, ApprovalStep step) {
        List<String> names = new ArrayList<>();
        if (step == null) return names;
        if (step.getRoles() != null && !step.getRoles().isEmpty()) {
            for (ApprovalStep.Role role : step.getRoles()) {
                for (String name : candidateNames(roles, role.getRoleKey(), role.getRoleName())) {
                    if (!names.contains(name)) names.add(name);
                }
            }
        }
        if (names.isEmpty()) {
            for (String name : candidateNames(roles, step.getSelectedRoleKey(), step.getSelectedRoleName())) {
                if (!names.contains(name)) names.add(name);
            }
        }
        return names;
    }

    /** 当前操作者是否为配置角色下的在职成员。 */
    public boolean isMemberOfRole(List<Role> roles, Actor actor, String... keys) {
        if (actor == null || actor.id() == null || actor.id().isBlank()) return false;
        String actorId = actor.id().trim();
        for (RoleMember member : activeMembersForRoles(roles, keys)) {
            if (matchesActor(member, actorId)) return true;
        }
        return false;
    }

    /** 成员的用户标识、成员标识或员工标识任一与操作者一致即视为同一人。 */
    public boolean matchesActor(RoleMember member, String actorId) {
        if (member == null || actorId == null || actorId.isBlank()) return false;
        String id = actorId.trim();
        return id.equals(trim(member.getUserId())) || id.equals(trim(member.getMemberId())) || id.equals(trim(member.getStaffId()));
    }

    /** 任务角色列可能保存角色标识或历史角色名称，统一解析为角色展示名。 */
    public String roleDisplayName(List<Role> roles, String fallback, String... keys) {
        for (Role role : matchingRoles(roles, keys)) {
            if (role.getName() != null && !role.getName().isBlank()) return role.getName();
        }
        return fallback;
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }
}
