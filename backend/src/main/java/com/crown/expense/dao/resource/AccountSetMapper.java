/**
 * 统一机构表数据访问接口：根节点 / 账套 / 部门共用 feikong_resource_department。
 * 层级关系完全由 parent_id 表达，不依赖 type_id。
 */
package com.crown.expense.dao.resource;

import com.crown.expense.pojo.resource.Department;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface AccountSetMapper {
    /** 查询组织下全部未删除机构节点（含根节点/账套/部门）。 */
    List<Department> selectOrgs(@Param("organizationId") String organizationId);
    List<Department> selectDirectoryOrgs(@Param("organizationId") String organizationId);
    int updateDepartmentFeeCategory(@Param("organizationId") String organizationId,
                                    @Param("departmentId") String departmentId,
                                    @Param("category") String category,
                                    @Param("updatedBy") String updatedBy);
    List<Map<String, Object>> selectPaymentMethods(@Param("organizationId") String organizationId,
                                                   @Param("accountSetCode") String accountSetCode);
    Map<String, Object> selectPaymentMethod(@Param("organizationId") String organizationId,
                                            @Param("accountSetCode") String accountSetCode,
                                            @Param("paymentMethodId") String paymentMethodId);
    int countPaymentMethod(@Param("organizationId") String organizationId,
                           @Param("accountSetCode") String accountSetCode,
                           @Param("subjectCode") String subjectCode,
                           @Param("paymentChannelName") String paymentChannelName,
                           @Param("auxiliaryAccount") String auxiliaryAccount,
                           @Param("excludePaymentMethodId") String excludePaymentMethodId);
    int insertPaymentMethod(@Param("paymentMethodId") String paymentMethodId,
                            @Param("organizationId") String organizationId,
                            @Param("accountSetCode") String accountSetCode,
                            @Param("subjectCode") String subjectCode,
                            @Param("subjectName") String subjectName,
                            @Param("paymentChannelName") String paymentChannelName,
                            @Param("auxiliaryAccount") String auxiliaryAccount,
                            @Param("actorId") String actorId);
    int updatePaymentMethod(@Param("organizationId") String organizationId,
                            @Param("accountSetCode") String accountSetCode,
                            @Param("paymentMethodId") String paymentMethodId,
                            @Param("subjectCode") String subjectCode,
                            @Param("subjectName") String subjectName,
                            @Param("paymentChannelName") String paymentChannelName,
                            @Param("auxiliaryAccount") String auxiliaryAccount,
                            @Param("actorId") String actorId);
    int deletePaymentMethod(@Param("organizationId") String organizationId,
                            @Param("accountSetCode") String accountSetCode,
                            @Param("paymentMethodId") String paymentMethodId);
}
