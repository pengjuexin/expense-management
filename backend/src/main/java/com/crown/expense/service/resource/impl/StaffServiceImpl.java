/**
 * 基于独立表的员工基础资料业务实现。
 */
package com.crown.expense.service.resource.impl;

import com.crown.expense.common.Jsons;
import com.crown.expense.common.PageResult;
import com.crown.expense.dao.resource.StaffMapper;
import com.crown.expense.pojo.resource.Staff;
import com.crown.expense.security.Actor;
import com.crown.expense.service.resource.StaffService;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class StaffServiceImpl implements StaffService {
    private final StaffMapper mapper;
    private final Jsons jsons;

    public StaffServiceImpl(StaffMapper mapper, Jsons jsons) {
        this.mapper = mapper;
        this.jsons = jsons;
    }

    @Override
    public List<Staff> list(Actor actor) {
        return mapper.selectAll(actor.organizationId());
    }

    @Override
    public PageResult<Staff> page(int pageNum, int pageSize, String keyword, String status, String department,
                                  String accountSetCode, List<String> departmentIds, List<String> departmentNames, Actor actor) {
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        long total = mapper.count(actor.organizationId(), keyword, filterValue(status), filterValue(department), filterValue(accountSetCode), departmentIds, departmentNames);
        long offset = (long) (safePage - 1) * safeSize;
        List<Staff> records = mapper.page(actor.organizationId(), keyword, filterValue(status), filterValue(department), filterValue(accountSetCode),
                departmentIds, departmentNames, safeSize, offset);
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
        if (actor.name() == null || actor.name().isBlank()) return null;
        List<Staff> nameMatches = mapper.selectAll(actor.organizationId()).stream()
                .filter(staff -> actor.name().equals(staff.getName()))
                .toList();
        return nameMatches.size() == 1 ? nameMatches.get(0) : null;
    }

    @Override
    public Staff save(String id, Staff body, Actor actor) {
        Staff staff = body == null ? new Staff() : body;
        String requested = id != null ? id : staff.getId();
        staff.setId(requested == null || requested.isBlank() ? UUID.randomUUID().toString() : requested);
        staff.setName(emptyIfNull(staff.getName()));
        staff.setDepartment(emptyIfNull(staff.getDepartment()));
        staff.setPosition(emptyIfNull(staff.getPosition()));
        staff.setMobile(emptyIfNull(staff.getMobile()));
        staff.setCardNo(emptyIfNull(staff.getCardNo()));
        staff.setCertificateType(emptyIfNull(staff.getCertificateType()));
        staff.setCertificateNo(emptyIfNull(staff.getCertificateNo()));
        staff.setStatus(normalizeStatus(staff.getStatus()));
        staff.setAccountSetCode(emptyIfNull(staff.getAccountSetCode()));
        staff.setDepartmentId(emptyIfNull(staff.getDepartmentId()));
        mapper.upsert(staff, actor.organizationId(), actor.id());
        return mapper.selectOne(actor.organizationId(), staff.getId());
    }

    @Override
    public Object create(JsonNode body, Actor actor) {
        JsonNode rows = body == null ? null : body.get("rows");
        if (rows != null && rows.isArray()) {
            List<Staff> saved = new ArrayList<>();
            for (JsonNode row : rows) saved.add(save(null, toStaff(row), actor));
            return Map.of("count", saved.size(), "items", saved);
        }
        return save(null, toStaff(body), actor);
    }

    @Override
    public void delete(String id, Actor actor) {
        mapper.delete(actor.organizationId(), id);
    }

    @Override
    public Map<String, Object> sync(Actor actor) {
        List<Staff> rows = list(actor);
        return Map.of("items", rows, "staffCount", rows.size(), "source", "local-database");
    }

    /** 将请求 JSON 转为员工对象。 */
    private Staff toStaff(JsonNode node) {
        return node == null ? new Staff() : jsons.mapper().convertValue(node, Staff.class);
    }

    /** 状态缺省视为在职（1），并兼容历史中文取值。 */
    private static String normalizeStatus(String status) {
        if (status == null || status.isBlank()) return "1";
        String value = status.trim();
        if ("在职".equals(value)) return "1";
        if ("离职".equals(value)) return "0";
        return value;
    }

    /** 空字符串过滤条件转为 null，表示不限制。 */
    private static String filterValue(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }
}
