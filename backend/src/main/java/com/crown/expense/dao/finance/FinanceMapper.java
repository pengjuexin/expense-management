/**
 * 财务数据访问接口，SQL 位于 XML 映射文件。
 */
package com.crown.expense.dao.finance;

import org.apache.ibatis.annotations.Mapper;

import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;

@Mapper
public interface FinanceMapper {
    List<Map<String,Object>> vouchers(@Param("organizationId") String organizationId);
    long countVouchers(@Param("organizationId") String organizationId, @Param("type") String type, @Param("summary") String summary,
                       @Param("department") String department, @Param("status") String status);
    List<Map<String,Object>> pageVouchers(@Param("organizationId") String organizationId, @Param("type") String type, @Param("summary") String summary,
                       @Param("department") String department, @Param("status") String status, @Param("limit") int limit, @Param("offset") long offset);
    List<String> voucherForDocument(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    List<Map<String,Object>> voucherByIdOrNumber(@Param("organizationId") String organizationId, @Param("id") String id);
    int updateVoucherJson(@Param("organizationId") String organizationId, @Param("id") String id, @Param("json") String json);
    int markVoucherPushed(@Param("response") String response, @Param("id") String id);
    int invoiceClaimCount(@Param("organizationId") String organizationId, @Param("invoiceNo") String invoiceNo, @Param("documentId") String documentId);
    int deleteInvoiceClaims(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    int insertInvoiceClaim(@Param("organizationId") String organizationId, @Param("invoiceNo") String invoiceNo,
                           @Param("type") String type, @Param("documentId") String documentId,
                           @Param("invoiceDetailId") String invoiceDetailId);
    List<String> existingVoucherIds(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    int saveVoucher(@Param("id") String id, @Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId, @Param("documentNo") String documentNo, @Param("json") String json);
    int insertAttachment(@Param("id") String id, @Param("organizationId") String organizationId, @Param("name") String name, @Param("contentType") String contentType, @Param("size") long size, @Param("storageKey") String storageKey, @Param("actorId") String actorId);
    List<Map<String,Object>> attachment(@Param("id") String id, @Param("organizationId") String organizationId);
}
