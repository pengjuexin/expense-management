/**
 * 审批角色/岗位解析：审批任务不再绑定到具体某个人，而是在查询、展示和操作时按角色成员及其管理范围动态解析。
 */
package com.crown.expense.service.approval;


import com.crown.expense.common.Java8Compat;
import com.crown.expense.dao.approval.ApprovalMapper;
import com.crown.expense.pojo.approval.ApprovalStep;
import com.crown.expense.pojo.approval.RoleTaskScope;
import com.crown.expense.pojo.resource.Department;
import com.crown.expense.pojo.resource.Role;
import com.crown.expense.pojo.resource.RoleMember;
import com.crown.expense.pojo.resource.RoleMemberScope;
import com.crown.expense.pojo.resource.Staff;
import com.crown.expense.security.Actor;
import com.crown.expense.service.resource.AccountSetService;
import com.crown.expense.service.resource.RoleService;
import com.crown.expense.service.resource.StaffService;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class ApprovalRoleResolver {
    private final RoleService roleService;
    private final StaffService staffService;
    private final AccountSetService accountSetService;
    private final ApprovalMapper approvalMapper;

    public ApprovalRoleResolver(RoleService roleService, StaffService staffService,
                                AccountSetService accountSetService, ApprovalMapper approvalMapper) {
        this.roleService = roleService;
        this.staffService = staffService;
        this.accountSetService = accountSetService;
        this.approvalMapper = approvalMapper;
    }

    /** 读取组织下全部角色及成员，作为本次动态解析的快照。 */
    public List<Role> roles(Actor actor) {
        return roleService.list(actor);
    }

    /** 审批参与者解析上下文：角色成员、员工所属机构、部门层级。 */
    public ScopeContext context(Actor actor) {
        List<Role> roles = roleService.list(actor);
        Map<String, Staff> staffById = new HashMap<>();
        for (Staff staff : staffService.list(actor)) {
            if (staff != null && staff.getId() != null && !Java8Compat.isBlank(staff.getId())) {
                staffById.put(staff.getId().trim(), staff);
            }
        }
        List<Department> departments = accountSetService.departments(actor);
        Map<String, Department> departmentById = new HashMap<>();
        Map<String, List<String>> childrenByParent = new HashMap<>();
        if (departments != null) {
            for (Department department : departments) {
                if (department == null || department.getId() == null || Java8Compat.isBlank(department.getId())) continue;
                String id = department.getId().trim();
                departmentById.put(id, department);
                String parentId = department.getParentId();
                if (parentId != null && !Java8Compat.isBlank(parentId)) {
                    childrenByParent.computeIfAbsent(parentId.trim(), ignored -> new ArrayList<>()).add(id);
                }
            }
        }
        return new ScopeContext(roles, staffById, departmentById, childrenByParent);
    }

    /** 解析单据所属部门/门店的组织标识：优先取表单保存的 departmentId，其次按部门名称匹配机构树。 */
    public String documentDepartmentId(String organizationId, String type, String documentId) {
        if (organizationId == null || type == null || documentId == null) return null;
        String id = approvalMapper.selectDocumentDepartmentId(organizationId, type, documentId);
        return id == null || Java8Compat.isBlank(id) ? null : id.trim();
    }

    /** 离职或停用的成员不参与审批。 */
    public boolean isActiveMember(RoleMember member) {
        if (member == null) return false;
        String status = member.getStatus();
        if (status == null || Java8Compat.isBlank(status)) return true;
        String trimmed = status.trim();
        String normalized = trimmed.toLowerCase();
        return !("0".equals(normalized) || "离职".equals(trimmed)
                || "inactive".equals(normalized) || "disabled".equals(normalized));
    }

    /** 配置中的角色标识、名称或编码是否与角色匹配。 */
    public boolean matches(Role role, String value) {
        if (role == null || value == null || Java8Compat.isBlank(value)) return false;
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

    /** 当前操作者关联的全部身份标识（登录 ID、成员 ID、员工 ID），兼容历史 userId 与 staffId 不一致的多角色数据。 */
    public List<String> actorIds(ScopeContext context, Actor actor) {
        return new ArrayList<>(personIdentifiers(context, actor));
    }

    /** 成员对应的员工所在机构（部门或门店）；优先按员工档案关联。 */
    public String staffOrgId(ScopeContext context, RoleMember member) {
        if (context == null || member == null) return null;
        for (String candidate : new String[]{member.getStaffId(), member.getUserId()}) {
            if (candidate == null || Java8Compat.isBlank(candidate)) continue;
            Staff staff = context.staffById.get(candidate.trim());
            if (staff != null && staff.getOrgId() != null && !Java8Compat.isBlank(staff.getOrgId())) {
                return staff.getOrgId().trim();
            }
        }
        return null;
    }

    /** 按管理范围类型计算成员可处理的部门/门店标识；all[0]=true 表示全部组织。 */
    public List<String> scopeOrgIds(ScopeContext context, RoleMember member, boolean[] all) {
        List<String> result = new ArrayList<>();
        if (member == null) return result;
        RoleMemberScope scope = member.getScope();
        String type = scope == null || scope.getType() == null || Java8Compat.isBlank(scope.getType())
                ? "department" : scope.getType().trim().toLowerCase();
        if ("organization".equals(type)) {
            if (all != null && all.length > 0) all[0] = true;
            return result;
        }
        if ("selected".equals(type)) {
            if (scope.getDepartments() != null) {
                for (String id : scope.getDepartments()) {
                    if (id != null && !Java8Compat.isBlank(id) && !result.contains(id.trim())) result.add(id.trim());
                }
            }
            return result;
        }
        String staffOrg = staffOrgId(context, member);
        if ("children".equals(type)) {
            List<String> roots = new ArrayList<>();
            if (staffOrg != null) {
                roots.add(staffOrg);
            } else if (scope.getDepartments() != null) {
                for (String id : scope.getDepartments()) {
                    if (id != null && !Java8Compat.isBlank(id)) roots.add(id.trim());
                }
            }
            LinkedHashSet<String> seen = new LinkedHashSet<>();
            ArrayDeque<String> queue = new ArrayDeque<>(roots);
            while (!queue.isEmpty()) {
                String id = queue.poll();
                if (id == null || !seen.add(id)) continue;
                if (context != null) queue.addAll(context.childrenByParent.getOrDefault(id, Java8Compat.listOf()));
            }
            result.addAll(seen);
            return result;
        }
        // 本部门 + 本门店（默认）：成员本人所在部门或门店；员工档案缺失时兼容使用指定组织快照。
        if (staffOrg != null) {
            result.add(staffOrg);
        } else if (scope.getDepartments() != null) {
            for (String id : scope.getDepartments()) {
                if (id != null && !Java8Compat.isBlank(id) && !result.contains(id.trim())) result.add(id.trim());
            }
        }
        return result;
    }

    /** 成员的管理范围是否覆盖单据所属部门/门店。 */
    public boolean scopeCovers(ScopeContext context, RoleMember member, String documentDepartmentId) {
        if (member == null) return false;
        RoleMemberScope scope = member.getScope();
        String type = scope == null || scope.getType() == null || Java8Compat.isBlank(scope.getType())
                ? "department" : scope.getType().trim().toLowerCase();
        if ("organization".equals(type)) return true;
        if (documentDepartmentId == null || Java8Compat.isBlank(documentDepartmentId)) return false;
        return scopeOrgIds(context, member, null).contains(documentDepartmentId.trim());
    }

    /** 当前操作者对应的全部身份标识：同一人员（相同员工档案 staffId）在多个角色成员记录中
     * 可能使用不同的 userId / staffId，这里按员工标识闭包合并，保证多角色范围全部生效。
     */
    public Set<String> personIdentifiers(ScopeContext context, Actor actor) {
        return personIdentifiers(context == null ? Java8Compat.listOf() : context.getRoles(), actor == null ? null : actor.id());
    }

    /** 按角色成员记录计算某身份标识对应的同一人员全部标识（含传入标识本身）。 */
    public Set<String> personIdentifiers(List<Role> roles, String actorId) {
        Set<String> identifiers = new LinkedHashSet<>();
        if (actorId == null || Java8Compat.isBlank(actorId)) return identifiers;
        identifiers.add(actorId.trim());
        if (roles == null) return identifiers;
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Role role : roles) {
                if (role == null || role.getMembers() == null) continue;
                for (RoleMember member : role.getMembers()) {
                    String userId = trim(member.getUserId());
                    String staffId = trim(member.getStaffId());
                    boolean known = identifiers.contains(userId) || identifiers.contains(staffId);
                    if (!known) continue;
                    if (addIdentifier(identifiers, userId)) changed = true;
                    if (addIdentifier(identifiers, staffId)) changed = true;
                }
            }
        }
        return identifiers;
    }

    private boolean addIdentifier(Set<String> identifiers, String value) {
        return value != null && !Java8Compat.isBlank(value) && identifiers.add(value.trim());
    }

    /** 当前操作者按自身各角色归属可审批的任务范围，供待办列表 SQL 动态过滤；多角色范围合并生效。 */
    public List<RoleTaskScope> taskScopes(ScopeContext context, Actor actor) {
        List<RoleTaskScope> result = new ArrayList<>();
        if (context == null || actor == null || actor.id() == null || Java8Compat.isBlank(actor.id())) return result;
        Set<String> actorIds = personIdentifiers(context, actor);
        for (Role role : context.roles) {
            if (Boolean.FALSE.equals(role.getEnabled()) || role.getMembers() == null) continue;
            boolean matched = false;
            boolean all = false;
            LinkedHashSet<String> orgIds = new LinkedHashSet<>();
            for (RoleMember member : role.getMembers()) {
                if (!isActiveMember(member) || !matchesActor(member, actorIds)) continue;
                matched = true;
                boolean[] allHolder = new boolean[]{false};
                List<String> memberOrgIds = scopeOrgIds(context, member, allHolder);
                if (allHolder[0]) all = true;
                else orgIds.addAll(memberOrgIds);
            }
            if (!matched) continue;
            if (all) {
                result.add(new RoleTaskScope(role.getId(), role.getName(), role.getCode(), true, Java8Compat.listOf()));
            } else if (!orgIds.isEmpty()) {
                result.add(new RoleTaskScope(role.getId(), role.getName(), role.getCode(), false, new ArrayList<>(orgIds)));
            }
        }
        return result;
    }

    /** 当前操作者管理范围覆盖的组织标识（合并其全部在职角色）；all[0]=true 表示覆盖全部组织。 */
    public List<String> manageableOrgIds(ScopeContext context, Actor actor, boolean[] all) {
        if (all != null && all.length > 0) all[0] = false;
        LinkedHashSet<String> orgIds = new LinkedHashSet<>();
        List<RoleTaskScope> scopes = taskScopes(context, actor);
        // 未分配任何在职角色时不做限制（兼容本地演示身份）。
        if (scopes.isEmpty()) {
            if (all != null && all.length > 0) all[0] = true;
            return new ArrayList<>();
        }
        for (RoleTaskScope scope : scopes) {
            if (scope.isAll()) {
                if (all != null && all.length > 0) all[0] = true;
                return new ArrayList<>();
            }
            orgIds.addAll(scope.getOrgIds());
        }
        return new ArrayList<>(orgIds);
    }

    /** 角色匹配且在管理范围内覆盖单据部门的在职成员。 */
    public List<RoleMember> scopedMembers(ScopeContext context, String documentDepartmentId, String... keys) {
        Map<String, RoleMember> byIdentity = new LinkedHashMap<>();
        if (context == null) return new ArrayList<>();
        for (Role role : matchingRoles(context.roles, keys)) {
            for (RoleMember member : activeMembers(role)) {
                if (!scopeCovers(context, member, documentDepartmentId)) continue;
                String identity = memberIdentity(member);
                if (identity != null) byIdentity.putIfAbsent(identity, member);
            }
        }
        return new ArrayList<>(byIdentity.values());
    }

    /** 角色与管理范围都匹配的在职候选人姓名。 */
    public List<String> scopedCandidateNames(ScopeContext context, String documentDepartmentId, String... keys) {
        List<String> names = new ArrayList<>();
        for (RoleMember member : scopedMembers(context, documentDepartmentId, keys)) {
            String name = memberName(member);
            if (name != null && !names.contains(name)) names.add(name);
        }
        return names;
    }

    /** 流程步骤配置角色在当前单据部门范围内的候选人姓名。 */
    public List<String> scopedCandidateNamesForStep(ScopeContext context, String documentDepartmentId, ApprovalStep step) {
        List<String> names = new ArrayList<>();
        if (step == null) return names;
        if (step.getRoles() != null && !step.getRoles().isEmpty()) {
            for (ApprovalStep.Role role : step.getRoles()) {
                for (String name : scopedCandidateNames(context, documentDepartmentId, role.getRoleKey(), role.getRoleName())) {
                    if (!names.contains(name)) names.add(name);
                }
            }
        }
        if (names.isEmpty()) {
            for (String name : scopedCandidateNames(context, documentDepartmentId, step.getSelectedRoleKey(), step.getSelectedRoleName())) {
                if (!names.contains(name)) names.add(name);
            }
        }
        return names;
    }

    /** 当前操作者是否属于配置角色且在管理范围内覆盖单据部门；同一人员的多个角色标识统一匹配。 */
    public boolean hasScopedMember(ScopeContext context, Actor actor, String documentDepartmentId, String... keys) {
        if (context == null || actor == null || actor.id() == null || Java8Compat.isBlank(actor.id())) return false;
        Set<String> actorIds = personIdentifiers(context, actor);
        for (Role role : matchingRoles(context.roles, keys)) {
            for (RoleMember member : activeMembers(role)) {
                if (matchesActor(member, actorIds) && scopeCovers(context, member, documentDepartmentId)) return true;
            }
        }
        return false;
    }

    /** 配置角色在单据部门范围内是否至少有一名在职成员。 */
    public boolean hasScopedCandidate(ScopeContext context, String documentDepartmentId, String... keys) {
        return !scopedMembers(context, documentDepartmentId, keys).isEmpty();
    }

    /** 成员可用于匹配操作者的身份标识。 */
    public String memberIdentity(RoleMember member) {
        if (member == null) return null;
        for (String value : new String[]{member.getStaffId(), member.getUserId()}) {
            if (value != null && !Java8Compat.isBlank(value)) return value.trim();
        }
        return null;
    }

    /** 成员展示姓名，缺失时退回身份标识。 */
    public String memberName(RoleMember member) {
        if (member == null) return null;
        String name = member.getName();
        if (name != null && !Java8Compat.isBlank(name)) return name;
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
        if (actor == null || actor.id() == null || Java8Compat.isBlank(actor.id())) return false;
        Set<String> actorIds = personIdentifiers(roles, actor.id());
        for (RoleMember member : activeMembersForRoles(roles, keys)) {
            if (matchesActor(member, actorIds)) return true;
        }
        return false;
    }

    /** 成员的用户或员工任一标识落在同一人员标识集合内即视为同一人。 */
    public boolean matchesActor(RoleMember member, Set<String> actorIds) {
        if (member == null || actorIds == null || actorIds.isEmpty()) return false;
        for (String value : new String[]{member.getUserId(), member.getStaffId()}) {
            String trimmed = trim(value);
            if (trimmed != null && !trimmed.isEmpty() && actorIds.contains(trimmed)) return true;
        }
        return false;
    }

    /** 成员的用户标识、成员标识或员工标识任一与操作者一致即视为同一人。 */
    public boolean matchesActor(RoleMember member, String actorId) {
        if (member == null || actorId == null || Java8Compat.isBlank(actorId)) return false;
        String id = actorId.trim();
        return id.equals(trim(member.getUserId())) || id.equals(trim(member.getStaffId()));
    }

    /** 任务角色列可能保存角色标识或历史角色名称，统一解析为角色展示名。 */
    public String roleDisplayName(List<Role> roles, String fallback, String... keys) {
        for (Role role : matchingRoles(roles, keys)) {
            if (role.getName() != null && !Java8Compat.isBlank(role.getName())) return role.getName();
        }
        return fallback;
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    /** 一次请求内复用的角色、员工与组织快照。 */
    public static class ScopeContext {
        private final List<Role> roles;
        private final Map<String, Staff> staffById;
        private final Map<String, Department> departmentById;
        private final Map<String, List<String>> childrenByParent;

        public ScopeContext(List<Role> roles, Map<String, Staff> staffById,
                            Map<String, Department> departmentById, Map<String, List<String>> childrenByParent) {
            this.roles = roles == null ? Java8Compat.listOf() : roles;
            this.staffById = staffById == null ? Java8Compat.mapOf() : staffById;
            this.departmentById = departmentById == null ? Java8Compat.mapOf() : departmentById;
            this.childrenByParent = childrenByParent == null ? Java8Compat.mapOf() : childrenByParent;
        }

        public List<Role> getRoles() { return roles; }
        public Map<String, Staff> getStaffById() { return staffById; }
        public Map<String, Department> getDepartmentById() { return departmentById; }
        public Map<String, List<String>> getChildrenByParent() { return childrenByParent; }
    }
}
