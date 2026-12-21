/**
 * 基于独立表的项目管理基础资料业务实现。
 */
package com.crown.expense.service.resource.impl;



import java.util.stream.Collectors;
import com.crown.expense.common.Java8Compat;
import com.crown.expense.common.PageResult;
import com.crown.expense.common.ApiException;
import com.crown.expense.dao.resource.ManagedProjectMapper;
import com.crown.expense.pojo.resource.ManagedProject;
import com.crown.expense.security.Actor;
import com.crown.expense.service.resource.ManagedProjectService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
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
        if (value == null || Java8Compat.isBlank(value)) return null;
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
        project.setId(requested == null || Java8Compat.isBlank(requested) ? UUID.randomUUID().toString() : requested);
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
    @Transactional
    public int importBatch(List<ManagedProject> projects, Actor actor) {
        if (projects == null || projects.isEmpty()) return 0;
        Set<String> codes = new HashSet<>();
        for (ManagedProject project : projects) {
            project.setId(project.getId() == null || Java8Compat.isBlank(project.getId()) ? UUID.randomUUID().toString() : project.getId());
            project.setCode(emptyIfNull(project.getCode()).trim());
            project.setName(emptyIfNull(project.getName()).trim());
            project.setOrganization(emptyIfNull(project.getOrganization()).trim());
            project.setManager(emptyIfNull(project.getManager()).trim());
            if (!codes.add(project.getCode().toLowerCase(Locale.ROOT))) throw ApiException.conflict("导入文件中存在重复项目编码：" + project.getCode());
        }
        int imported = 0;
        for (int start = 0; start < projects.size(); start += 250) {
            List<ManagedProject> batch = projects.subList(start, Math.min(start + 250, projects.size()));
            List<String> existing = mapper.findExistingCodes(actor.organizationId(), batch.stream().map(ManagedProject::getCode).collect(Collectors.toList()));
            if (!existing.isEmpty()) throw ApiException.conflict("项目编码已存在：" + existing.get(0));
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
