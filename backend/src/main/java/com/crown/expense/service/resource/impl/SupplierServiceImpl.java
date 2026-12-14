/**
 * 基于独立表的供应商基础资料业务实现。
 */
package com.crown.expense.service.resource.impl;

import com.crown.expense.common.PageResult;
import com.crown.expense.common.ApiException;
import com.crown.expense.pojo.resource.Supplier;
import com.crown.expense.dao.resource.SupplierMapper;
import com.crown.expense.security.Actor;
import com.crown.expense.service.resource.SupplierService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class SupplierServiceImpl implements SupplierService {
    private final SupplierMapper mapper;

    public SupplierServiceImpl(SupplierMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<Supplier> list(Actor actor) {
        return mapper.selectAll(actor.organizationId());
    }

    @Override
    public List<Supplier> options(Actor actor) {
        return mapper.selectOptions(actor.organizationId());
    }

    @Override
    public PageResult<Supplier> page(int pageNum, int pageSize, String keyword, Actor actor) {
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        long offset = (long) (safePage - 1) * safeSize;
        List<Supplier> records = mapper.page(actor.organizationId(), keyword, safeSize, offset);
        long total = records.isEmpty() ? 0 : records.get(0).getTotalCount();
        return new PageResult<>(safePage, safeSize, total, records);
    }

    @Override
    public Supplier get(String id, Actor actor) {
        return mapper.selectOne(actor.organizationId(), id);
    }

    @Override
    public Supplier save(String id, Supplier body, Actor actor) {
        Supplier supplier = body == null ? new Supplier() : body;
        String requested = id != null ? id : supplier.getId();
        supplier.setId(requested == null || requested.isBlank() ? UUID.randomUUID().toString() : requested);
        supplier.setCode(emptyIfNull(supplier.getCode()));
        supplier.setName(emptyIfNull(supplier.getName()));
        supplier.setShortName(emptyIfNull(supplier.getShortName()));
        supplier.setCategory(emptyIfNull(supplier.getCategory()));
        supplier.setRegion(emptyIfNull(supplier.getRegion()));
        supplier.setIndustry(emptyIfNull(supplier.getIndustry()));
        supplier.setAddress(emptyIfNull(supplier.getAddress()));
        supplier.setLanguage(emptyIfNull(supplier.getLanguage()));
        if (mapper.countByCode(actor.organizationId(), supplier.getCode(), supplier.getId()) > 0) {
            throw ApiException.conflict("供应商编码已存在");
        }
        mapper.upsert(supplier, actor.organizationId(), actor.id());
        return mapper.selectOne(actor.organizationId(), supplier.getId());
    }

    @Override
    public void delete(String id, Actor actor) {
        mapper.delete(actor.organizationId(), id);
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }
}
