/**
 * 角色与角色成员数据访问接口。
 */
package com.crown.expense.dao.resource;

import com.crown.expense.pojo.resource.Role;
import com.crown.expense.pojo.resource.RoleMember;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RoleMapper {
    /** 查询组织下全部角色。 */
    List<Role> selectRoles(@Param("organizationId") String organizationId);

    /** 统计组织下符合条件的角色数量。 */
    long countRoles(@Param("organizationId") String organizationId, @Param("keyword") String keyword,
                    @Param("status") String status);

    /** 分页查询组织下符合条件的角色。 */
    List<Role> pageRoles(@Param("organizationId") String organizationId, @Param("keyword") String keyword,
                         @Param("status") String status, @Param("limit") int limit, @Param("offset") long offset);

    /** 查询单个角色。 */
    Role selectRole(@Param("organizationId") String organizationId, @Param("id") String id);

    /** 新增或更新角色。 */
    int upsertRole(@Param("role") Role role, @Param("organizationId") String organizationId,
                   @Param("actorId") String actorId);

    /** 删除角色。 */
    int deleteRole(@Param("organizationId") String organizationId, @Param("id") String id);

    /** 查询角色下全部成员。 */
    List<RoleMember> selectMembers(@Param("organizationId") String organizationId, @Param("roleId") String roleId);
    long countMembers(@Param("organizationId") String organizationId, @Param("roleId") String roleId, @Param("keyword") String keyword);
    List<RoleMember> pageMembers(@Param("organizationId") String organizationId, @Param("roleId") String roleId, @Param("keyword") String keyword,
                                 @Param("limit") int limit, @Param("offset") long offset);
    List<String> memberUserIds(@Param("organizationId") String organizationId, @Param("roleId") String roleId);

    /** 查询单个角色成员。 */
    RoleMember selectMember(@Param("organizationId") String organizationId, @Param("id") String id);

    /** 新增或更新角色成员。 */
    int upsertMember(@Param("member") RoleMember member, @Param("organizationId") String organizationId,
                     @Param("actorId") String actorId);

    /** 删除单个角色成员。 */
    int deleteMember(@Param("organizationId") String organizationId, @Param("id") String id);

    /** 删除角色下全部成员。 */
    int deleteMembersByRole(@Param("organizationId") String organizationId, @Param("roleId") String roleId);
}
