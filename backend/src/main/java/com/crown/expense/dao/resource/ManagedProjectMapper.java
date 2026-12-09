/**
 * 项目管理基础资料数据访问接口。
 */
package com.crown.expense.dao.resource;

import com.crown.expense.pojo.resource.ManagedProject;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ManagedProjectMapper {
    /** 查询组织下全部项目。 */
    List<ManagedProject> selectAll(@Param("organizationId") String organizationId);

    /** 统计组织下符合条件的项目数量。 */
    long count(@Param("organizationId") String organizationId, @Param("keyword") String keyword);

    /** 检查同一组织内是否已有其他项目使用该编码。 */
    long countByCode(@Param("organizationId") String organizationId, @Param("code") String code,
                     @Param("excludeId") String excludeId);

    /** 分页查询组织下符合条件的项目。 */
    List<ManagedProject> page(@Param("organizationId") String organizationId, @Param("keyword") String keyword,
                              @Param("limit") int limit, @Param("offset") long offset);

    /** 查询单个项目。 */
    ManagedProject selectOne(@Param("organizationId") String organizationId, @Param("id") String id);

    /** 新增或更新项目。 */
    int upsert(@Param("project") ManagedProject project, @Param("organizationId") String organizationId,
               @Param("actorId") String actorId);

    /** 删除项目。 */
    int delete(@Param("organizationId") String organizationId, @Param("id") String id);
}
