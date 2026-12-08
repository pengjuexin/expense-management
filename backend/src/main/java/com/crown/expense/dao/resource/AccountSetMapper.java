/**
 * 账套与部门基础资料数据访问接口。
 */
package com.crown.expense.dao.resource;

import com.crown.expense.pojo.resource.AccountSet;
import com.crown.expense.pojo.resource.Department;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AccountSetMapper {
    /** 查询组织下全部账套。 */
    List<AccountSet> selectAccounts(@Param("organizationId") String organizationId);

    /** 查询单个账套。 */
    AccountSet selectAccount(@Param("organizationId") String organizationId, @Param("id") String id);

    /** 按账套编码查询。 */
    AccountSet selectAccountByCode(@Param("organizationId") String organizationId, @Param("code") String code);

    /** 新增或更新账套。 */
    int upsertAccount(@Param("account") AccountSet account, @Param("organizationId") String organizationId,
                      @Param("actorId") String actorId);

    /** 删除账套。 */
    int deleteAccount(@Param("organizationId") String organizationId, @Param("id") String id);

    /** 统计组织下部门数量。 */
    long countDepartments(@Param("organizationId") String organizationId);

    /** 查询组织下全部部门（扁平结构）。 */
    List<Department> selectDepartments(@Param("organizationId") String organizationId);

    /** 查询指定账套下的全部部门（扁平结构）。 */
    List<Department> selectDepartmentsByAccount(@Param("organizationId") String organizationId,
                                                @Param("accountSetId") String accountSetId);

    /** 新增或更新部门。 */
    int upsertDepartment(@Param("department") Department department, @Param("organizationId") String organizationId,
                         @Param("actorId") String actorId);

    /** 删除单个部门。 */
    int deleteDepartment(@Param("organizationId") String organizationId, @Param("id") String id);

    /** 删除指定账套下的全部部门。 */
    int deleteDepartmentsByAccount(@Param("organizationId") String organizationId,
                                   @Param("accountSetId") String accountSetId);
}
