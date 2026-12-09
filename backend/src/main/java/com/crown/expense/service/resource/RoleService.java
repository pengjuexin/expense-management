/**
 * 角色及角色成员业务接口。
 */
package com.crown.expense.service.resource;

import com.crown.expense.common.PageResult;
import com.crown.expense.pojo.resource.Role;
import com.crown.expense.pojo.resource.RoleMember;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public interface RoleService {
    /** 查询组织下全部角色，并附带各自成员。 */
    List<Role> list(Actor actor);
    List<Role> options(Actor actor);

    /** 分页查询角色，并附带各自成员。 */
    PageResult<Role> page(int pageNum, int pageSize, String keyword, String status, Actor actor);

    /** 查询单个角色，附带成员。 */
    Role get(String id, Actor actor);

    /** 新增或更新角色；id 为空时使用请求体中的 id，均缺失时生成 UUID。 */
    Role save(String id, Role body, Actor actor);

    /** 删除角色及其全部成员。 */
    void delete(String id, Actor actor);

    /** 查询角色下的成员。 */
    List<RoleMember> members(String roleId, Actor actor);
    PageResult<RoleMember> pageMembers(String roleId, int pageNum, int pageSize, String keyword, Actor actor);
    List<String> memberUserIds(String roleId, Actor actor);

    /** 批量分配成员；body 携带 userIds 与 scope。 */
    List<RoleMember> assignMembers(String roleId, JsonNode body, Actor actor);

    /** 更新单个成员的管理范围；body 携带 scope。 */
    RoleMember updateMember(String roleId, String memberId, JsonNode body, Actor actor);

    /** 移除单个成员。 */
    void removeMember(String roleId, String memberId, Actor actor);

    /** 批量移除成员；body 携带 memberIds。 */
    void removeMembers(String roleId, JsonNode body, Actor actor);
}
