/**
 * 基于独立表的角色及角色成员业务实现。
 */
package com.crown.expense.service.resource.impl;

import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.common.PageResult;
import com.crown.expense.dao.resource.RoleMapper;
import com.crown.expense.dao.resource.StaffMapper;
import com.crown.expense.pojo.resource.Role;
import com.crown.expense.pojo.resource.RoleMember;
import com.crown.expense.pojo.resource.RoleMemberScope;
import com.crown.expense.pojo.resource.Staff;
import com.crown.expense.security.Actor;
import com.crown.expense.service.resource.RoleService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class RoleServiceImpl implements RoleService {
    private final RoleMapper mapper;
    private final StaffMapper staffMapper;
    private final Jsons jsons;

    public RoleServiceImpl(RoleMapper mapper, StaffMapper staffMapper, Jsons jsons) {
        this.mapper = mapper;
        this.staffMapper = staffMapper;
        this.jsons = jsons;
    }

    @Override
    public List<Role> list(Actor actor) {
        List<Role> roles = mapper.selectRoles(actor.organizationId());
        attachMembers(roles, actor.organizationId());
        return roles;
    }

    @Override
    public List<Role> options(Actor actor) { return mapper.selectRoles(actor.organizationId()); }

    @Override
    public PageResult<Role> page(int pageNum, int pageSize, String keyword, String status, Actor actor) {
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        long offset = (long) (safePage - 1) * safeSize;
        List<Role> records = mapper.pageRoles(actor.organizationId(), keyword, filterValue(status), safeSize, offset);
        long total = records.isEmpty() ? 0 : records.get(0).getTotalCount();
        attachMembers(records, actor.organizationId());
        return new PageResult<>(safePage, safeSize, total, records);
    }

    /** 一次性批量加载角色成员并按 roleId 分组回填，避免逐角色查询。 */
    private void attachMembers(List<Role> roles, String organizationId) {
        if (roles == null || roles.isEmpty()) return;
        List<String> roleIds = roles.stream().map(Role::getId)
                .filter(id -> id != null && !id.isBlank()).distinct().toList();
        Map<String, List<RoleMember>> membersByRole = new HashMap<>();
        if (!roleIds.isEmpty()) {
            for (RoleMember member : mapper.selectMembersByRoles(organizationId, roleIds)) {
                membersByRole.computeIfAbsent(member.getRoleId(), ignored -> new ArrayList<>()).add(member);
            }
        }
        for (Role role : roles) role.setMembers(membersByRole.getOrDefault(role.getId(), List.of()));
    }

    @Override
    public Role get(String id, Actor actor) {
        Role role = mapper.selectRole(actor.organizationId(), id);
        if (role != null) role.setMembers(mapper.selectMembers(actor.organizationId(), id));
        return role;
    }

    @Override
    public Role save(String id, Role body, Actor actor) {
        Role role = body == null ? new Role() : body;
        String requested = id != null ? id : role.getId();
        role.setId(requested == null || requested.isBlank() ? UUID.randomUUID().toString() : requested);
        role.setName(emptyIfNull(role.getName()));
        role.setDescription(emptyIfNull(role.getDescription()));
        role.setCode(normalizeCode(role.getCode(), role.getId()));
        role.setEnabled(role.getEnabled() == null ? Boolean.TRUE : role.getEnabled());
        mapper.upsertRole(role, actor.organizationId(), actor.id());
        return get(role.getId(), actor);
    }

    @Override
    public void delete(String id, Actor actor) {
        mapper.deleteMembersByRole(actor.organizationId(), id);
        mapper.deleteRole(actor.organizationId(), id);
    }

    @Override
    public List<RoleMember> members(String roleId, Actor actor) {
        return mapper.selectMembers(actor.organizationId(), roleId);
    }

    @Override
    public PageResult<RoleMember> pageMembers(String roleId, int pageNum, int pageSize, String keyword, Actor actor) {
        if (mapper.selectRole(actor.organizationId(), roleId) == null) throw ApiException.notFound("角色不存在");
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        long offset = (long) (safePage - 1) * safeSize;
        List<RoleMember> records = mapper.pageMembers(actor.organizationId(), roleId, filterValue(keyword), safeSize, offset);
        long total = records.isEmpty() ? 0 : records.get(0).getTotalCount();
        return new PageResult<>(safePage, safeSize, total, records);
    }

    @Override
    public List<String> memberUserIds(String roleId, Actor actor) {
        if (mapper.selectRole(actor.organizationId(), roleId) == null) throw ApiException.notFound("角色不存在");
        return mapper.memberUserIds(actor.organizationId(), roleId);
    }

    @Override
    public List<RoleMember> assignMembers(String roleId, JsonNode body, Actor actor) {
        if (mapper.selectRole(actor.organizationId(), roleId) == null) throw ApiException.notFound("角色不存在");
        RoleMemberScope scope = readScope(body);
        List<RoleMember> saved = new ArrayList<>();
        JsonNode ids = body == null ? null : body.get("userIds");
        if (ids != null && ids.isArray()) {
            for (JsonNode userIdNode : ids) {
                String userId = userIdNode.asText();
                if (userId == null || userId.isBlank()) continue;
                RoleMember member = buildMember(roleId, userId, scope, actor);
                mapper.upsertMember(member, actor.organizationId(), actor.id());
                saved.add(mapper.selectMember(actor.organizationId(), member.getId()));
            }
        }
        return saved;
    }

    @Override
    public RoleMember updateMember(String roleId, String memberId, JsonNode body, Actor actor) {
        String id = roleId + ":" + memberId;
        RoleMember current = mapper.selectMember(actor.organizationId(), id);
        if (current == null) throw ApiException.notFound("角色成员不存在");
        current.setScope(readScope(body));
        mapper.upsertMember(current, actor.organizationId(), actor.id());
        return mapper.selectMember(actor.organizationId(), id);
    }

    @Override
    public void removeMember(String roleId, String memberId, Actor actor) {
        mapper.deleteMember(actor.organizationId(), roleId + ":" + memberId);
    }

    @Override
    public void removeMembers(String roleId, JsonNode body, Actor actor) {
        JsonNode ids = body == null ? null : body.get("memberIds");
        if (ids == null || !ids.isArray()) return;
        for (JsonNode item : ids) {
            String value = item.isObject()
                    ? jsons.text(item, "memberId", jsons.text(item, "id", ""))
                    : item.asText();
            if (value == null || value.isBlank()) continue;
            String key = value.startsWith(roleId + ":") ? value : roleId + ":" + value;
            mapper.deleteMember(actor.organizationId(), key);
        }
    }

    /** 以员工资料组装角色成员。 */
    private RoleMember buildMember(String roleId, String userId, RoleMemberScope scope, Actor actor) {
        Staff staff = staffMapper.selectOne(actor.organizationId(), userId);
        RoleMember member = new RoleMember();
        member.setId(roleId + ":" + userId);
        member.setRoleId(roleId);
        member.setMemberId(userId);
        member.setUserId(userId);
        member.setStaffId(userId);
        if (staff != null) {
            member.setName(staff.getName());
            member.setDepartment(staff.getOrgName());
            member.setStatus(staff.getEmpSts());
        }
        member.setScope(scope);
        normalizeMember(member);
        return member;
    }

    /** 读取请求中的管理范围，缺省为“本部门 + 本门店”。 */
    private RoleMemberScope readScope(JsonNode body) {
        JsonNode node = body == null ? null : body.get("scope");
        if (node == null || node.isNull()) return defaultScope();
        if (node.isTextual()) {
            RoleMemberScope scope = defaultScope();
            scope.setType(node.asText());
            return scope;
        }
        return jsons.mapper().convertValue(node, RoleMemberScope.class);
    }

    private static RoleMemberScope defaultScope() {
        RoleMemberScope scope = new RoleMemberScope();
        scope.setType("department");
        scope.setDepartments(new ArrayList<>());
        return scope;
    }

    /** 保证字符串字段非空，满足数据库 NOT NULL 约束。 */
    private static void normalizeMember(RoleMember member) {
        member.setMemberId(emptyIfNull(member.getMemberId()));
        member.setUserId(emptyIfNull(member.getUserId()));
        member.setStaffId(emptyIfNull(member.getStaffId()));
        member.setName(emptyIfNull(member.getName()));
        member.setDepartment(emptyIfNull(member.getDepartment()));
        member.setPosition(emptyIfNull(member.getPosition()));
        member.setMobile(emptyIfNull(member.getMobile()));
        member.setCardNo(emptyIfNull(member.getCardNo()));
        member.setCertificateType(emptyIfNull(member.getCertificateType()));
        member.setCertificateNo(emptyIfNull(member.getCertificateNo()));
        member.setStatus(emptyIfNull(member.getStatus()));
    }

    /** 角色编码缺省时以角色标识生成。 */
    private static String normalizeCode(String code, String id) {
        if (code != null && !code.isBlank()) return code.trim();
        String generated = "ROLE_" + (id == null ? UUID.randomUUID() : id);
        return generated.length() > 64 ? generated.substring(0, 64) : generated;
    }

    /** 空字符串过滤条件转为 null，表示不限制。 */
    private static String filterValue(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }
}
