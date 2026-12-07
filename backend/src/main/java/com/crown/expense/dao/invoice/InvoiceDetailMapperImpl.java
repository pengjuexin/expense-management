/**
 * 发票明细 Mapper 实现：将数据库访问请求转给 SQL Mapper。
 */
package com.crown.expense.dao.invoice;

import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Repository
public class InvoiceDetailMapperImpl implements InvoiceDetailMapper {
    private final InvoiceDetailSqlMapper sqlMapper;

    public InvoiceDetailMapperImpl(InvoiceDetailSqlMapper sqlMapper) {
        this.sqlMapper = sqlMapper;
    }

    @Override
    public List<Map<String, Object>> byDocument(String organizationId, String type, String documentId) {
        return sqlMapper.byDocument(organizationId, type, documentId);
    }

    @Override
    public Map<String, Object> findByDocumentAndInvoiceNo(String organizationId, String type, String documentId, String invoiceNo) {
        return sqlMapper.findByDocumentAndInvoiceNo(organizationId, type, documentId, invoiceNo);
    }

    @Override
    public Map<String, Object> passedByInvoiceNo(String organizationId, String invoiceNo, String documentId) {
        return sqlMapper.passedByInvoiceNo(organizationId, invoiceNo, documentId);
    }

    @Override
    public int deleteById(String invoiceDetailId) {
        return sqlMapper.deleteById(invoiceDetailId);
    }

    @Override
    public int deleteByDocument(String organizationId, String type, String documentId) {
        return sqlMapper.deleteByDocument(organizationId, type, documentId);
    }

    @Override
    public int upsert(String invoiceDetailId, String organizationId, String type, String documentId,
                      String invoiceCode, String invoiceNo, String taxRate, String invoiceDate,
                      BigDecimal amount, BigDecimal taxAmount, BigDecimal netAmount, String checkCode,
                      String verifyStatus, String verifyMessage) {
        return sqlMapper.upsert(invoiceDetailId, organizationId, type, documentId, invoiceCode, invoiceNo,
                taxRate, invoiceDate, amount, taxAmount, netAmount, checkCode, verifyStatus, verifyMessage);
    }
}
