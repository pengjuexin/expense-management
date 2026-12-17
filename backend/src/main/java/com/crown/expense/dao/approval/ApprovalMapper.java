/**
 * 审批数据访问接口，SQL 位于 XML 映射文件。
 */
package com.crown.expense.dao.approval;

import com.crown.expense.pojo.approval.ApprovalStep;
import com.crown.expense.pojo.approval.RoleTaskScope;
import org.apache.ibatis.annotations.Mapper;

import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;

@Mapper
public interface ApprovalMapper {
    int insertInstance(@Param("instanceId") String instanceId, @Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId, @Param("flowKey") String flowKey, @Param("flowVersionId") long flowVersionId);
    int deleteStepsByDocument(@Param("type") String type, @Param("documentId") String documentId);
    int deleteTasksByDocument(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    int deleteLogsByDocument(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    int deleteCcsByDocument(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    int deleteInstancesByDocument(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    Map<String, Object> selectInstanceByDocument(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    List<Map<String, Object>> selectPendingTasksByDocument(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    int insertSteps(@Param("instanceId") String instanceId, @Param("steps") List<ApprovalStep> steps);
    int insertStepRoles(@Param("rows") List<Map<String, Object>> rows);
    int insertStepConditions(@Param("rows") List<Map<String, Object>> rows);
    List<Map<String, Object>> selectStepsByInstance(@Param("instanceId") String instanceId);
    List<Map<String, Object>> selectStepsByInstanceIds(@Param("instanceIds") List<String> instanceIds);
    List<Map<String, Object>> selectStepRolesByStepIds(@Param("stepIds") List<String> stepIds);
    List<Map<String, Object>> selectStepConditionsByStepIds(@Param("stepIds") List<String> stepIds);
    int cancelPendingByDocument(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    int countSubmissions(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    int insertStartLog(@Param("organizationId") String organizationId, @Param("instanceId") String instanceId, @Param("type") String type, @Param("documentId") String documentId, @Param("nodeName") String nodeName, @Param("actorId") String actorId, @Param("actorName") String actorName, @Param("actionCode") String actionCode, @Param("actionLabel") String actionLabel);
    int updateTaskStatus(@Param("status") String status, @Param("taskId") String taskId);
    String lockInstance(@Param("instanceId") String instanceId);
    int cancelPendingByInstance(@Param("instanceId") String instanceId);
    int setInstanceStepAndStatus(@Param("step") int step, @Param("status") String status, @Param("instanceId") String instanceId);
    int setInstanceStep(@Param("step") int step, @Param("instanceId") String instanceId);
    int setInstanceStatus(@Param("status") String status, @Param("instanceId") String instanceId);
    int insertTask(@Param("taskId") String taskId, @Param("organizationId") String organizationId, @Param("instanceId") String instanceId, @Param("type") String type, @Param("documentId") String documentId, @Param("stepIndex") int stepIndex, @Param("nodeId") String nodeId, @Param("nodeName") String nodeName, @Param("role") String role, @Param("userId") String userId, @Param("userName") String userName);
    int skipPendingAtStep(@Param("instanceId") String instanceId, @Param("stepIndex") int stepIndex);
    int countPendingAtStep(@Param("instanceId") String instanceId, @Param("stepIndex") int stepIndex);
    int insertLog(@Param("organizationId") String organizationId, @Param("instanceId") String instanceId, @Param("type") String type, @Param("documentId") String documentId, @Param("taskId") String taskId, @Param("stepIndex") int stepIndex, @Param("nodeName") String nodeName, @Param("actorId") String actorId, @Param("actorName") String actorName, @Param("actionCode") String actionCode, @Param("actionLabel") String actionLabel, @Param("opinion") String opinion);
    List<Map<String, Object>> todoRows(@Param("actorIds") List<String> actorIds, @Param("organizationId") String organizationId,
                                       @Param("scopes") List<RoleTaskScope> scopes);
    List<Map<String, Object>> pageTodoRows(@Param("actorIds") List<String> actorIds, @Param("organizationId") String organizationId,
                       @Param("scopes") List<RoleTaskScope> scopes, @Param("documentNo") String documentNo,
                       @Param("businessType") String businessType, @Param("summary") String summary, @Param("applicant") String applicant, @Param("status") String status,
                       @Param("limit") int limit, @Param("offset") long offset);
    List<Map<String, Object>> doneRows(@Param("actorIds") List<String> actorIds, @Param("organizationId") String organizationId);
    List<Map<String, Object>> pageDoneRows(@Param("actorIds") List<String> actorIds, @Param("organizationId") String organizationId, @Param("documentNo") String documentNo,
                       @Param("businessType") String businessType, @Param("summary") String summary, @Param("applicant") String applicant, @Param("status") String status,
                       @Param("limit") int limit, @Param("offset") long offset);
    Map<String, Object> findTask(@Param("taskId") String taskId, @Param("type") String type, @Param("documentId") String documentId, @Param("organizationId") String organizationId);
    String selectDocumentDepartmentId(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    List<String> selectTaskRolesByDocument(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    int countActorApprovalLogs(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId, @Param("actorIds") List<String> actorIds);
    int countLegacyDirectTasks(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId, @Param("actorIds") List<String> actorIds);
}
