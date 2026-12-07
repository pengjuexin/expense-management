/**
 * Service 使用的单据数据访问接口，由 DocumentMapperImpl 转发到 XML SQL 映射。
 */
package com.crown.expense.dao.document;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface DocumentMapper {
    int nextSequence(String type, String month);
    Long lastInsertId();
    int countActiveTasks(String organizationId, String type,
                         String documentId, String userId);

    int insertDocument(String table, String id, String organizationId,
                       String documentNo, String formId,
                       String businessTypeId, long formVersion,
                       String documentTypeName, String summary,
                       String accountSet, String applicantId,
                       String applicantName, String department,
                       BigDecimal amount, String formData);
    int updateDocument(String table, String formId,
                       String businessTypeId, long formVersion,
                       String documentTypeName, String summary,
                       String accountSet, String department,
                       BigDecimal amount, String formData,
                       String id);
    int softDelete(String table, String id);
    int deleteInvoiceClaims(String organizationId, String type, String id);
    int markSubmitted(String table, String id);
    int markChangePending(String reason, String id);
    int insertChange(String changeId, String type, String id,
                     String payload, String reason, String actorId);
    int updateSubmittedAt(String id);
    int updateChangeApproved(String formId, String businessTypeId,
                             long formVersion, String documentTypeName,
                             String summary, String accountSet,
                             String department, BigDecimal amount,
                             String formData, String id);
    int updateChangeReturned(String id);
    int resolveChange(String status, String changeId);
    List<Map<String, Object>> listDocuments(String organizationId, String applicantId, String type);
    long countDocuments(String organizationId, String applicantId, String type);
    List<Map<String, Object>> pageDocuments(String organizationId, String applicantId,
                                            String type, int limit, long offset);
    List<Map<String, Object>> allByType(String table, String organizationId);
    Map<String, Object> findById(String table, String id);
    Map<String, Object> findByDocumentNo(String table, String documentNo, String organizationId);
    List<Map<String, Object>> approvalHistory(String organizationId, String type, String id);
    List<Map<String, Object>> preapprovalOptions(String organizationId);
    List<Map<String, Object>> projectReimbursements(String organizationId);
    Map<String, Object> latestPendingChange(String type, String id);
    int updateApprovalStatus(String table, String status,
                             String organizationId, String documentId);
}
