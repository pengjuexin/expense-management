/**
 * 业务服务接口：定义审批域的业务操作契约，由 ApprovalServiceImpl 实现。
 */
package com.crown.expense.service.approval;

import com.crown.expense.security.Actor;
import com.crown.expense.common.PageResult;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

public interface ApprovalService {
    /** 执行业务处理；关键参数：instanceId、organizationId、type、documentId、flowKey、flowVersionId、snapshot。 */
    void createInstance(String instanceId, String organizationId, String type, String documentId,
                        String flowKey, long flowVersionId, String snapshot);

    /** 执行业务处理；关键参数：organizationId、type、documentId。 */
    void cancelPendingByDocument(String organizationId, String type, String documentId);

    /** 执行业务处理；关键参数：organizationId、type、documentId。 */
    int countSubmissions(String organizationId, String type, String documentId);

    /** 执行业务处理；关键参数：organizationId、instanceId、type、documentId、nodeName、actorId、actorName、actionCode、actionLabel。 */
    void insertStartLog(String organizationId, String instanceId, String type, String documentId,
                        String nodeName, String actorId, String actorName, String actionCode, String actionLabel);

    /** 查询数据；关键参数：taskId、type、documentId、organizationId。 */
    Map<String, Object> findTask(String taskId, String type, String documentId, String organizationId);

    /** 更新数据；关键参数：status、taskId。 */
    void updateTaskStatus(String status, String taskId);

    /** 执行业务处理；关键参数：instanceId。 */
    void cancelPendingByInstance(String instanceId);

    /** 执行业务处理；关键参数：step、status、instanceId。 */
    void setInstanceStepAndStatus(int step, String status, String instanceId);

    /** 执行业务处理；关键参数：status、instanceId。 */
    void setInstanceStatus(String status, String instanceId);

    /** 执行业务处理；关键参数：step、instanceId。 */
    void setInstanceStep(int step, String instanceId);

    /** 执行业务处理；关键参数：taskId、organizationId、instanceId、type、documentId、stepIndex、nodeId、nodeName、role、userId、userName。 */
    void createTask(String taskId, String organizationId, String instanceId, String type, String documentId,
                    int stepIndex, String nodeId, String nodeName, String role, String userId, String userName);

    /** 执行业务处理；关键参数：instanceId、stepIndex。 */
    void skipPendingAtStep(String instanceId, int stepIndex);

    /** 执行业务处理；关键参数：instanceId、stepIndex。 */
    int countPendingAtStep(String instanceId, int stepIndex);

    /** 执行业务处理；关键参数：organizationId、instanceId、type、documentId、taskId、stepIndex、nodeName、actorId、actorName、actionCode、actionLabel、opinion。 */
    void insertLog(String organizationId, String instanceId, String type, String documentId, String taskId,
                   int stepIndex, String nodeName, String actorId, String actorName, String actionCode,
                   String actionLabel, String opinion);

    /** 查询数据；关键参数：tab、actor。 */
    List<JsonNode> list(String tab, Actor actor);
    PageResult<JsonNode> page(String tab, int pageNum, int pageSize, String documentNo, String businessType,
                              String summary, String applicant, String status, Actor actor);

    /** 执行业务处理；关键参数：actor。 */
    List<JsonNode> todos(Actor actor);

    /** 执行业务处理；关键参数：type、id、actor。 */
    List<JsonNode> history(String type, String id, Actor actor);
}
