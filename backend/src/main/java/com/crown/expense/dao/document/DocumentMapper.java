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
    Map<String, Object> nextPendingApprovalStep(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);

    int insertDocument(@Param("type") String type, @Param("id") String id, @Param("organizationId") String organizationId, @Param("documentNo") String documentNo, @Param("formId") String formId, @Param("businessTypeId") String businessTypeId, @Param("formVersion") long formVersion, @Param("documentTypeName") String documentTypeName, @Param("summary") String summary, @Param("accountSet") String accountSet, @Param("applicantId") String applicantId, @Param("applicantName") String applicantName, @Param("department") String department, @Param("amount") BigDecimal amount);
    int updateDocument(@Param("formId") String formId, @Param("businessTypeId") String businessTypeId, @Param("formVersion") long formVersion, @Param("documentTypeName") String documentTypeName, @Param("summary") String summary, @Param("accountSet") String accountSet, @Param("department") String department, @Param("amount") BigDecimal amount, @Param("id") String id);
    int softDelete(@Param("id") String id);
    int deleteInvoiceClaims(@Param("organizationId") String organizationId, @Param("type") String type, @Param("id") String id);
    int markSubmitted(@Param("type") String type, @Param("id") String id,
                      @Param("organizationId") String organizationId, @Param("status") String status);
    int markChangePending(@Param("reason") String reason, @Param("id") String id);
    int insertChange(Map<String, Object> change);
    int insertChangeField(Map<String, Object> field);
    List<Map<String, Object>> pendingChangeFields(@Param("changeId") String changeId);
    int updateSubmittedAt(@Param("id") String id);
    int updateChangeApproved(@Param("formId") String formId, @Param("businessTypeId") String businessTypeId, @Param("formVersion") long formVersion, @Param("documentTypeName") String documentTypeName, @Param("summary") String summary, @Param("accountSet") String accountSet, @Param("department") String department, @Param("amount") BigDecimal amount, @Param("id") String id);
    int updateChangeReturned(@Param("id") String id);
    int resolveChange(@Param("status") String status, @Param("changeId") String changeId);
    List<Map<String, Object>> listDocuments(@Param("organizationId") String organizationId, @Param("applicantIds") List<String> applicantIds, @Param("type") String type, @Param("documentNo") String documentNo, @Param("businessType") String businessType, @Param("summary") String summary, @Param("status") String status, @Param("allPreapprovals") boolean allPreapprovals);
    List<Map<String, Object>> pageDocuments(@Param("organizationId") String organizationId, @Param("applicantIds") List<String> applicantIds, @Param("type") String type, @Param("documentNo") String documentNo, @Param("businessType") String businessType, @Param("summary") String summary, @Param("status") String status, @Param("allPreapprovals") boolean allPreapprovals, @Param("limit") int limit, @Param("offset") long offset);
    List<String> distinctBusinessTypes(@Param("organizationId") String organizationId, @Param("applicantIds") List<String> applicantIds, @Param("type") String type, @Param("allPreapprovals") boolean allPreapprovals);
    List<Map<String, Object>> allByType(@Param("type") String type, @Param("organizationId") String organizationId);
    Map<String, Object> findById(@Param("type") String type, @Param("id") String id);
    Map<String, Object> findByDocumentNo(@Param("type") String type, @Param("documentNo") String documentNo, @Param("organizationId") String organizationId);
    Map<String, Object> lockById(@Param("type") String type, @Param("id") String id, @Param("organizationId") String organizationId);
    List<Map<String, Object>> approvalHistory(@Param("organizationId") String organizationId, @Param("type") String type, @Param("id") String id);
    List<Map<String, Object>> preapprovalOptions(@Param("organizationId") String organizationId, @Param("formIds") List<String> formIds);
    List<Map<String, Object>> projectAdvances(@Param("organizationId") String organizationId, @Param("preapprovalNo") String preapprovalNo,
                                               @Param("preapprovalNos") List<String> preapprovalNos);
    Map<String, Object> lockPreapprovalByNo(@Param("organizationId") String organizationId, @Param("documentNo") String documentNo);
    List<Map<String, Object>> pageProjectLedger(@Param("organizationId") String organizationId, @Param("preapprovalNo") String preapprovalNo, @Param("projectName") String projectName,
                            @Param("department") String department, @Param("applicant") String applicant, @Param("status") String status,
                            @Param("limit") int limit, @Param("offset") long offset);
    Map<String, Object> projectLedgerDetail(@Param("organizationId") String organizationId, @Param("documentId") String documentId);
    Map<String, Object> latestPendingChange(@Param("type") String type, @Param("id") String id);
    List<Map<String, Object>> budgetCommittedReimbursements(@Param("organizationId") String organizationId, @Param("preapprovalNos") List<String> preapprovalNos);
    List<Map<String, Object>> projectPaymentAmounts(@Param("organizationId") String organizationId, @Param("preapprovalNos") List<String> preapprovalNos);
    List<Map<String, Object>> lockCommittedReimbursements(@Param("organizationId") String organizationId, @Param("preapprovalNo") String preapprovalNo);
    int updateApprovalStatus(@Param("type") String type, @Param("status") String status, @Param("organizationId") String organizationId, @Param("documentId") String documentId);
}
