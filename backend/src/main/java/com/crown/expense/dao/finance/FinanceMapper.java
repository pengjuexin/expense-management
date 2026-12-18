/**
 * 财务数据访问接口，SQL 位于 XML 映射文件。
 */
package com.crown.expense.dao.finance;

import org.apache.ibatis.annotations.Mapper;

import org.apache.ibatis.annotations.Param;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Mapper
public interface FinanceMapper {
    List<Map<String,Object>> vouchers(@Param("organizationId") String organizationId);
    List<Map<String,Object>> pageVouchers(@Param("organizationId") String organizationId, @Param("type") String type, @Param("summary") String summary,
                       @Param("department") String department, @Param("status") String status, @Param("limit") int limit, @Param("offset") long offset);
    List<Map<String,Object>> voucherForDocument(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    List<Map<String,Object>> voucherByIdOrNumber(@Param("organizationId") String organizationId, @Param("id") String id);
    int updateVoucherEntries(@Param("organizationId") String organizationId, @Param("id") String id,
                             @Param("entriesJson") String entriesJson, @Param("debitTotal") BigDecimal debitTotal,
                             @Param("creditTotal") BigDecimal creditTotal, @Param("wireFeeConfirmed") boolean wireFeeConfirmed);
    int markVoucherPushed(@Param("id") String id);
    int markVoucherPaid(@Param("organizationId") String organizationId, @Param("id") String id);
    int invoiceClaimCount(@Param("organizationId") String organizationId, @Param("invoiceNo") String invoiceNo, @Param("documentId") String documentId);
    int deleteInvoiceClaims(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    String findClaimedInvoice(@Param("organizationId") String organizationId, @Param("documentId") String documentId,
                              @Param("invoiceNos") List<String> invoiceNos);
    int insertInvoiceClaims(@Param("organizationId") String organizationId, @Param("type") String type,
                            @Param("documentId") String documentId, @Param("claims") Map<String, String> claims);
    List<String> existingVoucherIds(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    int saveVoucher(@Param("voucher") Map<String,Object> voucher);
    int insertAttachment(@Param("id") String id, @Param("organizationId") String organizationId, @Param("name") String name, @Param("contentType") String contentType, @Param("size") long size, @Param("storageKey") String storageKey, @Param("actorId") String actorId);
    List<Map<String,Object>> attachment(@Param("id") String id, @Param("organizationId") String organizationId);
}
