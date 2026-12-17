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

    /** 查询全部部门（扁平结构，含所属账套编码/名称）。 */
    List<Department> departments(Actor actor);
    /** 更新末级部门的费用分类。 */
    Department updateDepartmentFeeCategory(String departmentId, String category, Actor actor);
    Map<String, Object> applicationDirectory(Actor actor);

    /** 组织架构树：根节点与账套列表（账套含部门树）。 */
    Map<String, Object> organizationTree(Actor actor);

    /** 组织架构同步结果：根节点、账套树、账套数与部门数。 */
    Map<String, Object> syncOrganizationTree(Actor actor);

    /** 校验编码对应的账套是否存在且启用。 */
    boolean existsEnabledAccount(String code, Actor actor);

    /** 查询、维护指定账套可供凭证使用的支付方式。 */
    List<Map<String, Object>> paymentMethods(String accountSetCode, Actor actor);
    Map<String, Object> paymentMethod(String accountSetCode, String paymentMethodId, Actor actor);
    Map<String, Object> createPaymentMethod(String accountSetCode, String subjectCode,
                                            String paymentChannelName, String auxiliaryAccount, Actor actor);
    Map<String, Object> updatePaymentMethod(String accountSetCode, String paymentMethodId,
                                            String subjectCode, String paymentChannelName,
                                            String auxiliaryAccount, Actor actor);
    void deletePaymentMethod(String accountSetCode, String paymentMethodId, Actor actor);
}
