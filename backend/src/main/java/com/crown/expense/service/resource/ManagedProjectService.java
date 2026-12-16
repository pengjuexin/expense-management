/**
 * 项目管理基础资料业务接口。
 */
package com.crown.expense.service.resource;

import com.crown.expense.common.PageResult;
import com.crown.expense.pojo.resource.ManagedProject;
import com.crown.expense.security.Actor;

import java.util.List;

public interface ManagedProjectService {
    List<ManagedProject> options(Actor actor);

    /** 分页查询项目。 */
    PageResult<ManagedProject> page(int pageNum, int pageSize, String code, String name, String organization,
                                    String manager, Actor actor);

    /** 查询单个项目。 */
    ManagedProject get(String id, Actor actor);

    /** 新增或更新项目；id 为空时使用请求体中的 id，均缺失时生成 UUID。 */
    ManagedProject save(String id, ManagedProject body, Actor actor);
    int importBatch(List<ManagedProject> projects, Actor actor);

    /** 删除项目。 */
    void delete(String id, Actor actor);
}
