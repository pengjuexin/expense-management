/**
 * 发票明细数据访问接口，由 InvoiceDetailMapperImpl 转发到 XML SQL 映射。
 */
package com.crown.expense.dao.invoice;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public interface InvoiceDetailMapper {
    List<Map<String, Object>> byDocument(String organizationId, String type, String documentId);

    Map<String, Object> findByDocumentAndInvoiceNo(String organizationId, String type, String documentId, String invoiceNo);

    Map<String, Object> passedByInvoiceNo(String organizationId, String invoiceNo, String documentId);

    int deleteById(String invoiceDetailId);

    int deleteByDocument(String organizationId, String type, String documentId);

    int upsert(String invoiceDetailId, String organizationId, String type, String documentId,
               String invoiceCode, String invoiceNo, String taxRate, String invoiceDate,
               BigDecimal amount, BigDecimal taxAmount, BigDecimal netAmount, String checkCode,
               String verifyStatus, String verifyMessage);
}
