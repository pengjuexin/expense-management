/**
 * 员工基础资料数据访问接口。
 */
package com.crown.expense.dao.resource;

import com.crown.expense.pojo.resource.Staff;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface StaffMapper {
    /** 查询组织下全部员工。 */
    List<Staff> selectAll(@Param("organizationId") String organizationId);

    /** 统计组织下符合条件的员工数量。 */
    long count(@Param("organizationId") String organizationId, @Param("keyword") String keyword,
               @Param("status") String status, @Param("department") String department, @Param("accountSetCode") String accountSetCode,
               @Param("departmentIds") List<String> departmentIds, @Param("departmentNames") List<String> departmentNames);

    /** 分页查询组织下符合条件的员工。 */
    List<Staff> page(@Param("organizationId") String organizationId, @Param("keyword") String keyword,
                     @Param("status") String status, @Param("department") String department, @Param("accountSetCode") String accountSetCode,
                     @Param("departmentIds") List<String> departmentIds, @Param("departmentNames") List<String> departmentNames,
                     @Param("limit") int limit, @Param("offset") long offset);

    /** 查询单个员工。 */
    Staff selectOne(@Param("organizationId") String organizationId, @Param("id") String id);

    /** 新增或更新员工。 */
    int upsert(@Param("staff") Staff staff, @Param("organizationId") String organizationId,
               @Param("actorId") String actorId);

    /** 删除员工。 */
    int delete(@Param("organizationId") String organizationId, @Param("id") String id);
}
