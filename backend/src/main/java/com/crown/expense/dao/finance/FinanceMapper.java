/**
 * Service 使用的财务数据访问接口，由 FinanceMapperImpl 转发到 XML SQL 映射。
 */
package com.crown.expense.dao.finance;

import java.util.List;
import java.util.Map;

public interface FinanceMapper {
    List<Map<String,Object>> vouchers(String organizationId);
    long countVouchers(String organizationId);
    List<Map<String,Object>> pageVouchers(String organizationId, int limit, long offset);
    List<String> voucherForDocument(String organizationId, String type, String documentId);
    List<Map<String,Object>> voucherByIdOrNumber(String organizationId, String id);
    int markVoucherPushed(String response, String id);
    int invoiceClaimCount(String organizationId, String invoiceNo, String documentId);
    int deleteInvoiceClaims(String organizationId, String type, String documentId);
    int insertInvoiceClaim(String organizationId, String invoiceNo, String type, String documentId, String invoiceJson);
    List<String> existingVoucherIds(String organizationId, String type, String documentId);
    int saveVoucher(String id, String organizationId, String type, String documentId, String documentNo, String json);
    int insertAttachment(String id, String organizationId, String name, String contentType, long size, String storageKey, String actorId);
    List<Map<String,Object>> attachment(String id, String organizationId);
}
