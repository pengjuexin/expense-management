/**
 * 账套与部门组织架构业务接口。
 */
package com.crown.expense.service.resource;

import com.crown.expense.pojo.resource.AccountSet;
import com.crown.expense.pojo.resource.Department;
import com.crown.expense.security.Actor;

import java.util.List;
import java.util.Map;

public interface AccountSetService {
    /** 查询账套列表，department 字段为部门树。 */
    List<AccountSet> list(Actor actor);

    /** 查询单个账套及部门树。 */
    AccountSet get(String id, Actor actor);

    /** 全量更新组织架构：按账套 + 部门树整体写入，未出现的节点将被软删除。 */
    List<AccountSet> updateOrganizationTree(List<AccountSet> body, Actor actor);

    /** 查询全部部门（扁平结构，含所属账套编码/名称）。 */
    List<Department> departments(Actor actor);
    Map<String, Object> applicationDirectory(Actor actor);

    /** 组织架构同步结果：账套树、账套数与部门数。 */
    Map<String, Object> syncOrganizationTree(Actor actor);

    /** 校验编码对应的账套是否存在且启用。 */
    boolean existsEnabledAccount(String code, Actor actor);
}
