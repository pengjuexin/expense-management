/**
 * 基础资料数据访问接口，SQL 位于 XML 映射文件。
 */
package com.crown.expense.dao.resource;

import org.apache.ibatis.annotations.Mapper;

import org.apache.ibatis.annotations.Param;
import java.util.Map;

import java.util.List;

/** Persistence mapper; SQL is defined in ResourceMapper.xml. */
@Mapper
public interface ResourceMapper {
    List<String> selectByType(@Param("type") String type, @Param("organizationId") String organizationId);
    long countByType(@Param("type") String type, @Param("organizationId") String organizationId, @Param("keyword") String keyword, @Param("status") String status, @Param("department") String department,
                     @Param("store") String store, @Param("lessor") String lessor, @Param("invoice") String invoice, @Param("contractNo") String contractNo,
                     @Param("leaseStatus") String leaseStatus, @Param("range") String range);
    List<String> pageByType(@Param("type") String type, @Param("organizationId") String organizationId, @Param("keyword") String keyword, @Param("status") String status, @Param("department") String department,
                     @Param("store") String store, @Param("lessor") String lessor, @Param("invoice") String invoice, @Param("contractNo") String contractNo,
                     @Param("leaseStatus") String leaseStatus, @Param("range") String range, @Param("limit") int limit, @Param("offset") long offset);
    List<String> selectByParent(@Param("type") String type, @Param("parentId") String parentId, @Param("organizationId") String organizationId);
    List<String> selectOne(@Param("type") String type, @Param("id") String id, @Param("organizationId") String organizationId);
    int upsert(@Param("type") String type, @Param("id") String id, @Param("organizationId") String organizationId, @Param("parentId") String parentId, @Param("sortOrder") int sortOrder, @Param("payload") String payload, @Param("actorId") String actorId);
    int delete(@Param("type") String type, @Param("id") String id, @Param("organizationId") String organizationId);
}
