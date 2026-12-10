/**
 * 员工基础资料业务接口。
 */
package com.crown.expense.service.resource;

import com.crown.expense.common.PageResult;
import com.crown.expense.pojo.resource.Staff;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

public interface StaffService {
    /** 查询组织下全部员工。 */
    List<Staff> list(Actor actor);

    /** 分页查询员工。 */
    PageResult<Staff> page(int pageNum, int pageSize, String keyword, String status, String department,
                           String accountSetCode, List<String> departmentIds, List<String> departmentNames, Actor actor);

    /** 查询单个员工。 */
    Staff get(String id, Actor actor);

    /** 根据当前登录身份匹配员工档案。 */
    Staff getCurrent(Actor actor);

    /** 全量更新员工：按 {rows:[...]} 整体写入，未出现的员工将被删除。 */
    List<Staff> updateAll(JsonNode body, Actor actor);

    /** 同步员工数据，返回当前本地数据快照。 */
    Map<String, Object> sync(Actor actor);
}
