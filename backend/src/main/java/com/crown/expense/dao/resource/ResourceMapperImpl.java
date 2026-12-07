package com.crown.expense.dao.resource;

import java.util.Map;
import java.util.List;
import org.springframework.stereotype.Repository;

/** 基础资料 Mapper 单例实现：将数据库访问请求转给 SQL Mapper。 */
@Repository
public class ResourceMapperImpl implements ResourceMapper {
    private final ResourceSqlMapper sqlMapper;

    public ResourceMapperImpl(ResourceSqlMapper sqlMapper) {
        this.sqlMapper = sqlMapper;
    }

    @Override
    public List<String> selectByType(String type, String organizationId) {
        return sqlMapper.selectByType(type, organizationId);
    }

    @Override
    public long countByType(String type, String organizationId, String keyword, String status, String department) {
        return sqlMapper.countByType(type, organizationId, keyword, status, department);
    }

    @Override
    public List<String> pageByType(String type, String organizationId, String keyword, String status, String department, int limit, long offset) {
        return sqlMapper.pageByType(type, organizationId, keyword, status, department, limit, offset);
    }

    @Override
    public List<String> selectByParent(String type, String parentId, String organizationId) {
        return sqlMapper.selectByParent(type, parentId, organizationId);
    }

    @Override
    public List<String> selectOne(String type, String id, String organizationId) {
        return sqlMapper.selectOne(type, id, organizationId);
    }

    @Override
    public int upsert(String type, String id, String organizationId,
               String parentId, int sortOrder, String payload, String actorId) {
        return sqlMapper.upsert(type, id, organizationId, parentId, sortOrder, payload, actorId);
    }

    @Override
    public int delete(String type, String id, String organizationId) {
        return sqlMapper.delete(type, id, organizationId);
    }
}
