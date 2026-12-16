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

    /** 查询同组织其他单据中占用该发票号码且处于审批中/审批完成的单据。 */
    Map<String, Object> activeWorkflowByInvoiceNo(@Param("organizationId") String organizationId,
                                                  @Param("invoiceNo") String invoiceNo,
                                                  @Param("documentId") String documentId);

    int deleteById(@Param("invoiceDetailId") String invoiceDetailId);
    int deleteByIds(@Param("invoiceDetailIds") List<String> invoiceDetailIds);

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
    int upsertBatch(@Param("rows") List<Map<String, Object>> rows);
}
