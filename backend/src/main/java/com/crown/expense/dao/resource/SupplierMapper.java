/**
 * 供应商基础资料数据访问接口。
 */
package com.crown.expense.dao.resource;

import com.crown.expense.pojo.resource.Supplier;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SupplierMapper {
    List<Supplier> selectOptions(@Param("organizationId") String organizationId);

    /** 检查同一组织内是否已有其他供应商使用该编码。 */
    long countByCode(@Param("organizationId") String organizationId, @Param("code") String code,
                     @Param("excludeId") String excludeId);
    List<String> findExistingCodes(@Param("organizationId") String organizationId, @Param("codes") List<String> codes);

    /** 分页查询组织下符合条件的供应商。 */
    List<Supplier> page(@Param("organizationId") String organizationId, @Param("code") String code,
                        @Param("name") String name, @Param("shortName") String shortName,
                        @Param("category") String category, @Param("region") String region,
                        @Param("industry") String industry, @Param("address") String address,
                        @Param("language") String language, @Param("limit") int limit, @Param("offset") long offset);

    /** 查询单个供应商。 */
    Supplier selectOne(@Param("organizationId") String organizationId, @Param("id") String id);

    /** 新增或更新供应商。 */
    int upsert(@Param("supplier") Supplier supplier, @Param("organizationId") String organizationId,
               @Param("actorId") String actorId);
    int upsertBatch(@Param("suppliers") List<Supplier> suppliers, @Param("organizationId") String organizationId,
                    @Param("actorId") String actorId);

    /** 删除供应商。 */
    int delete(@Param("organizationId") String organizationId, @Param("id") String id);
}
