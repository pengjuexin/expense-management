/**
 * 业务服务接口：定义单据域（报销、事前审批、预付款、借支）的业务操作契约，由 DocumentServiceImpl 实现。
 */
package com.crown.expense.service.document;

import com.crown.expense.security.Actor;
import com.crown.expense.common.PageResult;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public interface DocumentService {
    /** 执行业务处理；关键参数：type。 */
    String table(String type);

    /** 查询数据；关键参数：query、actor。 */
    List<JsonNode> list(DocumentQuery query, Actor actor);

    PageResult<JsonNode> page(int pageNum, int pageSize, DocumentQuery query, Actor actor);

    /** 当前用户可筛选的业务类型名称。 */
    List<String> distinctBusinessTypes(DocumentQuery query, Actor actor);

    /** 执行业务处理；关键参数：type、actor。 */
    List<JsonNode> allByType(String type, Actor actor);

    /** 查询数据；关键参数：type、id、actor。 */
    JsonNode get(String type, String id, Actor actor);

    /** 查询单据审批流程跟踪：流程步骤、待审批任务、具体审批人及历史记录。 */
    JsonNode flowTracking(String type, String id, Actor actor);

    /** 创建或保存数据；关键参数：type、payload、actor。 */
    JsonNode create(String type, JsonNode payload, Actor actor);

    /** 更新数据；关键参数：type、id、payload、actor。 */
    JsonNode update(String type, String id, JsonNode payload, Actor actor);

    /** 删除数据；关键参数：type、id、actor。 */
    void delete(String type, String id, Actor actor);

    /** 提交业务数据；关键参数：type、id、actor。 */
    JsonNode submit(String type, String id, Actor actor);
    JsonNode submitSaved(String type, JsonNode document, Actor actor);

    /** 执行业务处理；关键参数：type、id、payload、actor。 */
    JsonNode requestChange(String type, String id, JsonNode payload, Actor actor);

    /** 执行业务处理；关键参数：type、id。 */
    JsonNode latestPendingChange(String type, String id);

    /** 执行业务处理；关键参数：type、id、approved。 */
    void resolvePendingChange(String type, String id, boolean approved);

    /** 执行业务处理；关键参数：actor。 */
    List<JsonNode> preapprovalOptions(Actor actor);
    boolean canReadAllPreapprovals(Actor actor);

    /** 执行业务处理；关键参数：actor。 */
    List<JsonNode> projectLedger(Actor actor);
    PageResult<JsonNode> pageProjectLedger(int pageNum, int pageSize, String preapprovalNo, String projectName, String department, String applicant, String status, Actor actor);
    JsonNode projectLedgerDetail(String documentId, Actor actor);

    /** 查询数据；关键参数：type、id。 */
    JsonNode findRaw(String type, String id);
    void assertCanVerifyInvoices(String type, String id, Actor actor);

    /** 查询数据；关键参数：type、documentNo、organizationId。 */
    JsonNode findByDocumentNo(String type, String documentNo, String organizationId);

    /** 更新数据；关键参数：type、id、organizationId、status。 */
    void updateApprovalStatus(String type, String id, String organizationId, String status);
}
