/**
 * 统一机构表数据访问接口：根节点 / 账套 / 部门共用 feikong_resource_department。
 * 层级关系完全由 parent_id 表达，不依赖 type_id。
 */
package com.crown.expense.dao.resource;

import com.crown.expense.pojo.resource.Department;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AccountSetMapper {
    /** 查询根节点（parent_id 为空的顶层机构）。 */
    List<Department> selectRoots(@Param("organizationId") String organizationId);

    /** 查询组织下全部未删除机构节点（含根节点/账套/部门）。 */
    List<Department> selectOrgs(@Param("organizationId") String organizationId);
    List<Department> selectDirectoryOrgs(@Param("organizationId") String organizationId);

    /** 新增或更新机构节点。 */
    int upsertOrg(@Param("org") Department org, @Param("organizationId") String organizationId,
                  @Param("actorId") String actorId);

    /** 删除机构节点。 */
    int deleteOrg(@Param("organizationId") String organizationId, @Param("id") String id,
                  @Param("actorId") String actorId);
}
