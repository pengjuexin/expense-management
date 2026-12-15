/**
 * 基于独立表的项目管理基础资料业务实现。
 */
package com.crown.expense.service.resource.impl;

import com.crown.expense.common.PageResult;
import com.crown.expense.common.ApiException;
import com.crown.expense.dao.resource.ManagedProjectMapper;
import com.crown.expense.pojo.resource.ManagedProject;
import com.crown.expense.security.Actor;
import com.crown.expense.service.resource.ManagedProjectService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ManagedProjectServiceImpl implements ManagedProjectService {
    private final ManagedProjectMapper mapper;

    public ManagedProjectServiceImpl(ManagedProjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<ManagedProject> options(Actor actor) {
        return mapper.selectOptions(actor.organizationId());
    }

    @Override
    public PageResult<ManagedProject> page(int pageNum, int pageSize, String code, String name, String organization,
                                           String manager, Actor actor) {
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        long offset = (long) (safePage - 1) * safeSize;
        List<ManagedProject> records = mapper.page(actor.organizationId(), filterValue(code), filterValue(name),
                filterValue(organization), filterValue(manager), safeSize, offset);
        long total = records.isEmpty() ? 0 : records.get(0).getTotalCount();
        return new PageResult<>(safePage, safeSize, total, records);
    }

    /** 空字符串过滤条件转为 null，表示不限制。 */
    private static String filterValue(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim();
    }

    @Override
    public ManagedProject get(String id, Actor actor) {
        return mapper.selectOne(actor.organizationId(), id);
    }

    @Override
    public ManagedProject save(String id, ManagedProject body, Actor actor) {
        ManagedProject project = body == null ? new ManagedProject() : body;
        String requested = id != null ? id : project.getId();
        project.setId(requested == null || requested.isBlank() ? UUID.randomUUID().toString() : requested);
        project.setCode(emptyIfNull(project.getCode()));
        project.setName(emptyIfNull(project.getName()));
        project.setOrganization(emptyIfNull(project.getOrganization()));
        project.setManager(emptyIfNull(project.getManager()));
        if (mapper.countByCode(actor.organizationId(), project.getCode(), project.getId()) > 0) {
            throw ApiException.conflict("项目编码已存在");
        }
        mapper.upsert(project, actor.organizationId(), actor.id());
        return mapper.selectOne(actor.organizationId(), project.getId());
    }

    @Override
    public void delete(String id, Actor actor) {
        mapper.delete(actor.organizationId(), id);
    }

    private static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }
}
