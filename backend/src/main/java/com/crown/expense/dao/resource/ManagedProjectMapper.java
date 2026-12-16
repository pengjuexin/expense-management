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
    List<ManagedProject> selectOptions(@Param("organizationId") String organizationId);

    /** 检查同一组织内是否已有其他项目使用该编码。 */
    long countByCode(@Param("organizationId") String organizationId, @Param("code") String code,
                     @Param("excludeId") String excludeId);
    List<String> findExistingCodes(@Param("organizationId") String organizationId, @Param("codes") List<String> codes);

    /** 分页查询组织下符合条件的项目。 */
    List<ManagedProject> page(@Param("organizationId") String organizationId, @Param("code") String code,
                              @Param("name") String name, @Param("organization") String organization,
                              @Param("manager") String manager, @Param("limit") int limit, @Param("offset") long offset);

    /** 查询单个项目。 */
    ManagedProject selectOne(@Param("organizationId") String organizationId, @Param("id") String id);

    /** 新增或更新项目。 */
    int upsert(@Param("project") ManagedProject project, @Param("organizationId") String organizationId,
               @Param("actorId") String actorId);
    int upsertBatch(@Param("projects") List<ManagedProject> projects, @Param("organizationId") String organizationId,
                    @Param("actorId") String actorId);

    /** 删除项目。 */
    int delete(@Param("organizationId") String organizationId, @Param("id") String id);
}
