package com.crown.expense.dao.finance;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;

/** 财务 Mapper 单例实现：将数据库访问请求转给 SQL Mapper。 */
@Repository
public class FinanceMapperImpl implements FinanceMapper {
    private final FinanceSqlMapper sqlMapper;

    public FinanceMapperImpl(FinanceSqlMapper sqlMapper) {
        this.sqlMapper = sqlMapper;
    }

    @Override
    public List<Map<String,Object>> vouchers(String organizationId) {
        return sqlMapper.vouchers(organizationId);
    }

    @Override
    public long countVouchers(String organizationId) {
        return sqlMapper.countVouchers(organizationId);
    }

    @Override
    public List<Map<String,Object>> pageVouchers(String organizationId, int limit, long offset) {
        return sqlMapper.pageVouchers(organizationId, limit, offset);
    }

    @Override
    public List<String> voucherForDocument(String organizationId, String type, String documentId) {
        return sqlMapper.voucherForDocument(organizationId, type, documentId);
    }

    @Override
    public List<Map<String,Object>> voucherByIdOrNumber(String organizationId, String id) {
        return sqlMapper.voucherByIdOrNumber(organizationId, id);
    }

    @Override
    public int markVoucherPushed(String response, String id) {
        return sqlMapper.markVoucherPushed(response, id);
    }

    @Override
    public int invoiceClaimCount(String organizationId, String invoiceNo, String documentId) {
        return sqlMapper.invoiceClaimCount(organizationId, invoiceNo, documentId);
    }

    @Override
    public int deleteInvoiceClaims(String organizationId, String type, String documentId) {
        return sqlMapper.deleteInvoiceClaims(organizationId, type, documentId);
    }

    @Override
    public int insertInvoiceClaim(String organizationId, String invoiceNo, String type, String documentId, String invoiceJson) {
        return sqlMapper.insertInvoiceClaim(organizationId, invoiceNo, type, documentId, invoiceJson);
    }

    @Override
    public List<String> existingVoucherIds(String organizationId, String type, String documentId) {
        return sqlMapper.existingVoucherIds(organizationId, type, documentId);
    }

    @Override
    public int saveVoucher(String id, String organizationId, String type, String documentId, String documentNo, String json) {
        return sqlMapper.saveVoucher(id, organizationId, type, documentId, documentNo, json);
    }

    @Override
    public int insertAttachment(String id, String organizationId, String name, String contentType, long size, String storageKey, String actorId) {
        return sqlMapper.insertAttachment(id, organizationId, name, contentType, size, storageKey, actorId);
    }

    @Override
    public List<Map<String,Object>> attachment(String id, String organizationId) {
        return sqlMapper.attachment(id, organizationId);
    }
}
