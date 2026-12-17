/**
 * 业务服务接口：定义审批域的业务操作契约，由 ApprovalServiceImpl 实现。
 */
package com.crown.expense.service.approval;

import com.crown.expense.pojo.approval.ApprovalStep;
import com.crown.expense.security.Actor;
import com.crown.expense.common.PageResult;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;

public interface ApprovalService {
    /** 执行业务处理；关键参数：instanceId、organizationId、type、documentId、flowKey、flowVersionId。 */
    void createInstance(String instanceId, String organizationId, String type, String documentId,
                        String flowKey, long flowVersionId);

    /** 用关系化步骤替换实例当前步骤快照；重新提交时会先清理上一轮步骤。 */
    void replaceSteps(String instanceId, List<ApprovalStep> steps);

    /** 清理单据上一轮审批实例的步骤快照。 */
    void deleteStepsByDocument(String type, String documentId);

    /** 删除单据关联的审批实例、步骤、任务、日志和抄送记录。 */
    void deleteByDocument(String organizationId, String type, String documentId);

    /** 查询实例当前步骤快照。 */
    List<ApprovalStep> steps(String instanceId);

    /** 批量查询多个实例的步骤快照。 */
    Map<String, List<ApprovalStep>> stepsByInstanceIds(List<String> instanceIds);

    /** 执行业务处理；关键参数：organizationId、type、documentId。 */
    void cancelPendingByDocument(String organizationId, String type, String documentId);

    /** 执行业务处理；关键参数：organizationId、type、documentId。 */
    int countSubmissions(String organizationId, String type, String documentId);

    /** 执行业务处理；关键参数：organizationId、instanceId、type、documentId、nodeName、actorId、actorName、actionCode、actionLabel。 */
    void insertStartLog(String organizationId, String instanceId, String type, String documentId,
                        String nodeName, String actorId, String actorName, String actionCode, String actionLabel);

    /** 查询数据；关键参数：taskId、type、documentId、organizationId。 */
    Map<String, Object> findTask(String taskId, String type, String documentId, String organizationId);

    /** 更新任务状态并返回受影响行数，调用方据此判断是否已被其他审批人处理。 */
    int updateTaskStatus(String status, String taskId);

    /** 行锁锁定审批实例，串行化同一单据的并发审批操作；实例不存在时返回 null。 */
    String lockInstance(String instanceId);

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

    /** 查询单据当前审批实例的流程跟踪信息：步骤快照、待审批任务和具体审批人。 */
    Map<String, Object> tracking(String organizationId, String type, String documentId, Actor actor);

    /** 当前操作者是否可按角色管理范围或历史审批记录查看该单据的审批信息。 */
    boolean hasApprovalAccess(String type, String documentId, Actor actor);
}
