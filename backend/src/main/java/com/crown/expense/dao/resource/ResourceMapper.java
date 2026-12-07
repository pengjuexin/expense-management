/**
 * Service 使用的基础资料数据访问接口，由 ResourceMapperImpl 转发到 XML SQL 映射。
 */
package com.crown.expense.dao.resource;

import java.util.Map;

import java.util.List;

public interface ResourceMapper {
    List<String> selectByType(String type, String organizationId);
    long countByType(String type, String organizationId, String keyword, String status, String department);
    List<String> pageByType(String type, String organizationId, String keyword, String status, String department, int limit, long offset);
    List<String> selectByParent(String type, String parentId, String organizationId);
    List<String> selectOne(String type, String id, String organizationId);
    int upsert(String type, String id, String organizationId,
               String parentId, int sortOrder, String payload, String actorId);
    int delete(String type, String id, String organizationId);
}
