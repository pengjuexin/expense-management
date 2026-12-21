/**
 * 基于独立表的员工基础资料业务实现。
 */
package com.crown.expense.service.resource.impl;


import com.crown.expense.common.Java8Compat;
import com.crown.expense.common.PageResult;
import com.crown.expense.dao.resource.StaffMapper;
import com.crown.expense.pojo.resource.Staff;
import com.crown.expense.security.Actor;
import com.crown.expense.service.resource.StaffService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class StaffServiceImpl implements StaffService {
    private final StaffMapper mapper;

    public StaffServiceImpl(StaffMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<Staff> list(Actor actor) {
        return mapper.selectAll(actor.organizationId());
    }

    @Override
    public PageResult<Staff> page(int pageNum, int pageSize, String keyword, String status, String department,
                                  List<String> departmentIds, Actor actor) {
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        long offset = (long) (safePage - 1) * safeSize;
        List<Staff> records = mapper.page(actor.organizationId(), keyword, filterValue(status), filterValue(department),
                departmentIds, safeSize, offset);
        long total = records.isEmpty() ? 0 : records.get(0).getTotalCount();
        return new PageResult<>(safePage, safeSize, total, records);
    }

    @Override
    public Staff get(String id, Actor actor) {
        return mapper.selectOne(actor.organizationId(), id);
    }

    @Override
    public Staff getCurrent(Actor actor) {
        Staff byId = mapper.selectOne(actor.organizationId(), actor.id());
        if (byId != null) return byId;
        if (actor.name() == null || Java8Compat.isBlank(actor.name())) return null;
        List<Staff> nameMatches = mapper.selectByExactName(actor.organizationId(), actor.name());
        return nameMatches.size() == 1 ? nameMatches.get(0) : null;
    }

    @Override
    public Map<String, Object> sync(Actor actor) {
        List<Staff> rows = list(actor);
        return Java8Compat.mapOf("items", rows, "staffCount", rows.size(), "source", "local-database");
    }

    /** 空字符串过滤条件转为 null，表示不限制。 */
    private static String filterValue(String value) {
        if (value == null || Java8Compat.isBlank(value)) return null;
        return value.trim();
    }
}
