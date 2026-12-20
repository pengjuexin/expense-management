/**
 * 租赁基础资料及关联明细的 MyBatis Mapper 接口。
 */
package com.crown.expense.dao.resource;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface LeaseMapper {
    String selectIdByPreapproval(@Param("organizationId") String organizationId,
                                @Param("preapprovalNo") String preapprovalNo);

    int upsertApprovedLease(Map<String, Object> lease);
    /** 查询组织下全部租赁记录。 */
    List<Map<String, Object>> selectAll(@Param("organizationId") String organizationId);

    /** 分页查询租赁记录。 */
    List<Map<String, Object>> page(@Param("organizationId") String organizationId,
                                   @Param("store") String store, @Param("lessor") String lessor, @Param("invoice") String invoice,
                                   @Param("contractNo") String contractNo, @Param("status") String status, @Param("range") String range,
                                   @Param("limit") int limit, @Param("offset") long offset);

    /** 查询单条租赁记录。 */
    Map<String, Object> selectOne(@Param("organizationId") String organizationId, @Param("id") String id);

    String lockLease(@Param("organizationId") String organizationId, @Param("id") String id);

    Map<String, Object> advanceProgress(@Param("organizationId") String organizationId,
                                        @Param("preapprovalNo") String preapprovalNo);

    List<Map<String, Object>> advanceProgressByPreapprovals(@Param("organizationId") String organizationId,
                                                            @Param("preapprovalNos") List<String> preapprovalNos);

    /** 批量查询租赁关联预付款明细。 */
    List<Map<String, Object>> selectPrepayments(@Param("organizationId") String organizationId,
                                                @Param("leaseIds") List<String> leaseIds);

    List<Map<String, Object>> selectDocumentPrepayments(@Param("organizationId") String organizationId,
                                                        @Param("leaseIds") List<String> leaseIds);

    /** 批量查询租赁历史合同明细。 */
    List<Map<String, Object>> selectHistoryContracts(@Param("organizationId") String organizationId,
                                                     @Param("leaseIds") List<String> leaseIds);

}
