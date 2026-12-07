package com.crown.expense.dao.document;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;

/** 单据 Mapper 单例实现：将数据库访问请求转给 SQL Mapper。 */
@Repository
public class DocumentMapperImpl implements DocumentMapper {
    private final DocumentSqlMapper sqlMapper;

    public DocumentMapperImpl(DocumentSqlMapper sqlMapper) {
        this.sqlMapper = sqlMapper;
    }

    @Override
    public int nextSequence(String type, String month) {
        return sqlMapper.nextSequence(type, month);
    }

    @Override
    public Long lastInsertId() {
        return sqlMapper.lastInsertId();
    }

    @Override
    public int countActiveTasks(String organizationId, String type,
                         String documentId, String userId) {
        return sqlMapper.countActiveTasks(organizationId, type, documentId, userId);
    }

    @Override
    public int insertDocument(String table, String id, String organizationId,
                       String documentNo, String formId,
                       String businessTypeId, long formVersion,
                       String documentTypeName, String summary,
                       String accountSet, String applicantId,
                       String applicantName, String department,
                       BigDecimal amount, String formData) {
        return sqlMapper.insertDocument(table, id, organizationId, documentNo, formId, businessTypeId, formVersion, documentTypeName, summary, accountSet, applicantId, applicantName, department, amount, formData);
    }

    @Override
    public int updateDocument(String table, String formId,
                       String businessTypeId, long formVersion,
                       String documentTypeName, String summary,
                       String accountSet, String department,
                       BigDecimal amount, String formData,
                       String id) {
        return sqlMapper.updateDocument(table, formId, businessTypeId, formVersion, documentTypeName, summary, accountSet, department, amount, formData, id);
    }

    @Override
    public int softDelete(String table, String id) {
        return sqlMapper.softDelete(table, id);
    }

    @Override
    public int deleteInvoiceClaims(String organizationId, String type, String id) {
        return sqlMapper.deleteInvoiceClaims(organizationId, type, id);
    }

    @Override
    public int markSubmitted(String table, String id) {
        return sqlMapper.markSubmitted(table, id);
    }

    @Override
    public int markChangePending(String reason, String id) {
        return sqlMapper.markChangePending(reason, id);
    }

    @Override
    public int insertChange(String changeId, String type, String id,
                     String payload, String reason, String actorId) {
        return sqlMapper.insertChange(changeId, type, id, payload, reason, actorId);
    }

    @Override
    public int updateSubmittedAt(String id) {
        return sqlMapper.updateSubmittedAt(id);
    }

    @Override
    public int updateChangeApproved(String formId, String businessTypeId,
                             long formVersion, String documentTypeName,
                             String summary, String accountSet,
                             String department, BigDecimal amount,
                             String formData, String id) {
        return sqlMapper.updateChangeApproved(formId, businessTypeId, formVersion, documentTypeName, summary, accountSet, department, amount, formData, id);
    }

    @Override
    public int updateChangeReturned(String id) {
        return sqlMapper.updateChangeReturned(id);
    }

    @Override
    public int resolveChange(String status, String changeId) {
        return sqlMapper.resolveChange(status, changeId);
    }

    @Override
    public List<Map<String, Object>> listDocuments(String organizationId, String applicantId, String type) {
        return sqlMapper.listDocuments(organizationId, applicantId, type);
    }

    @Override
    public long countDocuments(String organizationId, String applicantId, String type) {
        return sqlMapper.countDocuments(organizationId, applicantId, type);
    }

    @Override
    public List<Map<String, Object>> pageDocuments(String organizationId, String applicantId,
                                            String type, int limit, long offset) {
        return sqlMapper.pageDocuments(organizationId, applicantId, type, limit, offset);
    }

    @Override
    public List<Map<String, Object>> allByType(String table, String organizationId) {
        return sqlMapper.allByType(table, organizationId);
    }

    @Override
    public Map<String, Object> findById(String table, String id) {
        return sqlMapper.findById(table, id);
    }

    @Override
    public Map<String, Object> findByDocumentNo(String table, String documentNo, String organizationId) {
        return sqlMapper.findByDocumentNo(table, documentNo, organizationId);
    }

    @Override
    public List<Map<String, Object>> approvalHistory(String organizationId, String type, String id) {
        return sqlMapper.approvalHistory(organizationId, type, id);
    }

    @Override
    public List<Map<String, Object>> preapprovalOptions(String organizationId) {
        return sqlMapper.preapprovalOptions(organizationId);
    }

    @Override
    public List<Map<String, Object>> projectReimbursements(String organizationId) {
        return sqlMapper.projectReimbursements(organizationId);
    }

    @Override
    public Map<String, Object> latestPendingChange(String type, String id) {
        return sqlMapper.latestPendingChange(type, id);
    }

    @Override
    public int updateApprovalStatus(String table, String status,
                             String organizationId, String documentId) {
        return sqlMapper.updateApprovalStatus(table, status, organizationId, documentId);
    }
}
