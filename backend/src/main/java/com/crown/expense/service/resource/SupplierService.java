/**
 * 供应商基础资料业务接口。
 */
package com.crown.expense.service.resource;

import com.crown.expense.common.PageResult;
import com.crown.expense.pojo.resource.Supplier;
import com.crown.expense.security.Actor;

import java.util.List;

public interface SupplierService {
    List<Supplier> options(Actor actor);

    /** 分页查询供应商。 */
    PageResult<Supplier> page(int pageNum, int pageSize, String code, String name, String shortName,
                              String category, String region, String industry, String address, String language,
                              Actor actor);

    /** 查询单个供应商。 */
    Supplier get(String id, Actor actor);

    /** 新增或更新供应商；id 为空时使用请求体中的 id，均缺失时生成 UUID。 */
    Supplier save(String id, Supplier body, Actor actor);
    int importBatch(List<Supplier> suppliers, Actor actor);

    /** 删除供应商。 */
    void delete(String id, Actor actor);
}
