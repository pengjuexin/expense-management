/**
 * 基于独立表的供应商基础资料业务实现。
 */
package com.crown.expense.service.resource.impl;



import java.util.stream.Collectors;
import com.crown.expense.common.Java8Compat;
import com.crown.expense.common.PageResult;
import com.crown.expense.common.ApiException;
import com.crown.expense.pojo.resource.Supplier;
import com.crown.expense.dao.resource.SupplierMapper;
import com.crown.expense.security.Actor;
import com.crown.expense.service.resource.SupplierService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class SupplierServiceImpl implements SupplierService {
    private final SupplierMapper mapper;

    public SupplierServiceImpl(SupplierMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<Supplier> options(Actor actor) {
        return mapper.selectOptions(actor.organizationId());
    }

    @Override
    public PageResult<Supplier> page(int pageNum, int pageSize, String code, String name, String shortName,
                                     String category, String region, String industry, String address, String language,
                                     Actor actor) {
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        long offset = (long) (safePage - 1) * safeSize;
        List<Supplier> records = mapper.page(actor.organizationId(), filterValue(code), filterValue(name),
                filterValue(shortName), filterValue(category), filterValue(region), filterValue(industry),
                filterValue(address), filterValue(language), safeSize, offset);
        long total = records.isEmpty() ? 0 : records.get(0).getTotalCount();
        return new PageResult<>(safePage, safeSize, total, records);
    }

    /** 空字符串过滤条件转为 null，表示不限制。 */
    private static String filterValue(String value) {
        if (value == null || Java8Compat.isBlank(value)) return null;
        return value.trim();
    }

    @Override
    public Supplier get(String id, Actor actor) {
        return mapper.selectOne(actor.organizationId(), id);
    }

    @Override
    public Supplier save(String id, Supplier body, Actor actor) {
        Supplier supplier = body == null ? new Supplier() : body;
        String requested = id != null ? id : supplier.getId();
        supplier.setId(requested == null || Java8Compat.isBlank(requested) ? UUID.randomUUID().toString() : requested);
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
    @Transactional
    public int importBatch(List<Supplier> suppliers, Actor actor) {
        if (suppliers == null || suppliers.isEmpty()) return 0;
        Set<String> codes = new HashSet<>();
        for (Supplier supplier : suppliers) {
            supplier.setId(supplier.getId() == null || Java8Compat.isBlank(supplier.getId()) ? UUID.randomUUID().toString() : supplier.getId());
            supplier.setCode(emptyIfNull(supplier.getCode()).trim());
            supplier.setName(emptyIfNull(supplier.getName()).trim());
            supplier.setShortName(emptyIfNull(supplier.getShortName()).trim());
            supplier.setCategory(emptyIfNull(supplier.getCategory()).trim());
            supplier.setRegion(emptyIfNull(supplier.getRegion()).trim());
            supplier.setIndustry(emptyIfNull(supplier.getIndustry()).trim());
            supplier.setAddress(emptyIfNull(supplier.getAddress()).trim());
            supplier.setLanguage(emptyIfNull(supplier.getLanguage()).trim());
            if (!codes.add(supplier.getCode().toLowerCase(Locale.ROOT))) throw ApiException.conflict("导入文件中存在重复供应商编码：" + supplier.getCode());
        }
        int imported = 0;
        for (int start = 0; start < suppliers.size(); start += 250) {
            List<Supplier> batch = suppliers.subList(start, Math.min(start + 250, suppliers.size()));
            List<String> existing = mapper.findExistingCodes(actor.organizationId(), batch.stream().map(Supplier::getCode).collect(Collectors.toList()));
            if (!existing.isEmpty()) throw ApiException.conflict("供应商编码已存在：" + existing.get(0));
            imported += mapper.upsertBatch(batch, actor.organizationId(), actor.id());
        }
        return imported;
    }

    @Override
    public void delete(String id, Actor actor) {
        mapper.delete(actor.organizationId(), id);
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }
}
