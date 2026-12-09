/**
 * 报销单数据访问接口，SQL 位于 XML 映射文件。
 */
package com.crown.expense.dao.document;

import org.apache.ibatis.annotations.Mapper;

import org.apache.ibatis.annotations.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface DocumentMapper {
    int nextSequence(@Param("type") String type, @Param("month") String month);
    Long lastInsertId();
    int countActiveTasks(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId, @Param("userId") String userId);

    int insertDocument(@Param("table") String table, @Param("id") String id, @Param("organizationId") String organizationId, @Param("documentNo") String documentNo, @Param("formId") String formId, @Param("businessTypeId") String businessTypeId, @Param("formVersion") long formVersion, @Param("documentTypeName") String documentTypeName, @Param("summary") String summary, @Param("accountSet") String accountSet, @Param("applicantId") String applicantId, @Param("applicantName") String applicantName, @Param("department") String department, @Param("amount") BigDecimal amount, @Param("formData") String formData);
    int updateDocument(@Param("table") String table, @Param("formId") String formId, @Param("businessTypeId") String businessTypeId, @Param("formVersion") long formVersion, @Param("documentTypeName") String documentTypeName, @Param("summary") String summary, @Param("accountSet") String accountSet, @Param("department") String department, @Param("amount") BigDecimal amount, @Param("formData") String formData, @Param("id") String id);
    int softDelete(@Param("table") String table, @Param("id") String id);
    int deleteInvoiceClaims(@Param("organizationId") String organizationId, @Param("type") String type, @Param("id") String id);
    int markSubmitted(@Param("table") String table, @Param("id") String id);
    int markChangePending(@Param("reason") String reason, @Param("id") String id);
    int insertChange(@Param("changeId") String changeId, @Param("type") String type, @Param("id") String id, @Param("payload") String payload, @Param("reason") String reason, @Param("actorId") String actorId);
    int updateSubmittedAt(@Param("id") String id);
    int updateChangeApproved(@Param("formId") String formId, @Param("businessTypeId") String businessTypeId, @Param("formVersion") long formVersion, @Param("documentTypeName") String documentTypeName, @Param("summary") String summary, @Param("accountSet") String accountSet, @Param("department") String department, @Param("amount") BigDecimal amount, @Param("formData") String formData, @Param("id") String id);
    int updateChangeReturned(@Param("id") String id);
    int resolveChange(@Param("status") String status, @Param("changeId") String changeId);
    List<Map<String, Object>> listDocuments(@Param("organizationId") String organizationId, @Param("applicantId") String applicantId, @Param("type") String type);
    long countDocuments(@Param("organizationId") String organizationId, @Param("applicantId") String applicantId, @Param("type") String type,
                        @Param("documentNo") String documentNo, @Param("businessType") String businessType,
                        @Param("summary") String summary, @Param("status") String status);
    List<Map<String, Object>> pageDocuments(@Param("organizationId") String organizationId, @Param("applicantId") String applicantId,
                        @Param("type") String type, @Param("documentNo") String documentNo, @Param("businessType") String businessType,
                        @Param("summary") String summary, @Param("status") String status, @Param("limit") int limit, @Param("offset") long offset);
    List<Map<String, Object>> allByType(@Param("table") String table, @Param("organizationId") String organizationId);
    Map<String, Object> findById(@Param("table") String table, @Param("id") String id);
    Map<String, Object> findByDocumentNo(@Param("table") String table, @Param("documentNo") String documentNo, @Param("organizationId") String organizationId);
    List<Map<String, Object>> approvalHistory(@Param("organizationId") String organizationId, @Param("type") String type, @Param("id") String id);
    List<Map<String, Object>> preapprovalOptions(@Param("organizationId") String organizationId);
    List<Map<String, Object>> projectReimbursements(@Param("organizationId") String organizationId);
    long countProjectLedger(@Param("organizationId") String organizationId, @Param("preapprovalNo") String preapprovalNo, @Param("projectName") String projectName,
                            @Param("department") String department, @Param("applicant") String applicant, @Param("status") String status);
    List<Map<String, Object>> pageProjectLedger(@Param("organizationId") String organizationId, @Param("preapprovalNo") String preapprovalNo, @Param("projectName") String projectName,
                            @Param("department") String department, @Param("applicant") String applicant, @Param("status") String status,
                            @Param("limit") int limit, @Param("offset") long offset);
    Map<String, Object> latestPendingChange(@Param("type") String type, @Param("id") String id);
    int updateApprovalStatus(@Param("table") String table, @Param("status") String status, @Param("organizationId") String organizationId, @Param("documentId") String documentId);
}
