/**
 * 业务服务接口：定义基础资料域（人员、角色、账套、部门、供应商、项目）的业务操作契约，由 ResourceServiceImpl 实现。
 */
package com.crown.expense.service.resource;

import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import com.crown.expense.common.PageResult;

import java.util.List;

public interface ResourceService {
    /** 查询数据；关键参数：type、actor。 */
    List<JsonNode> list(String type, Actor actor);
    PageResult<JsonNode> page(String type, int pageNum, int pageSize, String keyword, String status, String department, Actor actor);
    PageResult<JsonNode> pageLease(int pageNum, int pageSize, String store, String lessor, String invoice,
                                   String contractNo, String status, String range, Actor actor);

    /** 查询数据；关键参数：type、parentId、actor。 */
    List<JsonNode> listByParent(String type, String parentId, Actor actor);

    /** 查询数据；关键参数：type、id、actor。 */
    JsonNode get(String type, String id, Actor actor);

    /** 创建或保存数据；关键参数：type、id、parentId、sortOrder、payload、actor。 */
    JsonNode save(String type, String id, String parentId, int sortOrder, JsonNode payload, Actor actor);

    /** 删除数据；关键参数：type、id、actor。 */
    void delete(String type, String id, Actor actor);
}
