/**
 * 发票明细数据访问接口，SQL 位于 XML 映射文件。
 */
package com.crown.expense.dao.invoice;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface InvoiceDetailMapper {
    List<Map<String, Object>> byDocument(@Param("organizationId") String organizationId,
                                         @Param("type") String type,
                                         @Param("documentId") String documentId);

    Map<String, Object> findByDocumentAndInvoiceNo(@Param("organizationId") String organizationId,
                                                   @Param("type") String type,
                                                   @Param("documentId") String documentId,
                                                   @Param("invoiceNo") String invoiceNo);

    Map<String, Object> passedByInvoiceNo(@Param("organizationId") String organizationId,
                                          @Param("invoiceNo") String invoiceNo,
                                          @Param("documentId") String documentId);

    String findOtherPassedInvoice(@Param("organizationId") String organizationId, @Param("documentId") String documentId,
                                  @Param("invoiceNos") List<String> invoiceNos);

    int deleteById(@Param("invoiceDetailId") String invoiceDetailId);

    int deleteByDocument(@Param("organizationId") String organizationId,
                         @Param("type") String type,
                         @Param("documentId") String documentId);

    int upsert(@Param("invoiceDetailId") String invoiceDetailId,
               @Param("organizationId") String organizationId,
               @Param("type") String type,
               @Param("documentId") String documentId,
               @Param("invoiceType") String invoiceType,
               @Param("invoiceCode") String invoiceCode,
               @Param("invoiceNo") String invoiceNo,
               @Param("taxRate") String taxRate,
               @Param("invoiceDate") String invoiceDate,
               @Param("amount") BigDecimal amount,
               @Param("taxAmount") BigDecimal taxAmount,
               @Param("netAmount") BigDecimal netAmount,
               @Param("checkCode") String checkCode,
               @Param("verifyStatus") String verifyStatus,
               @Param("verifyMessage") String verifyMessage);
}
