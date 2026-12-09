/**
 * 审批数据访问接口，SQL 位于 XML 映射文件。
 */
package com.crown.expense.dao.approval;

import org.apache.ibatis.annotations.Mapper;

import org.apache.ibatis.annotations.Param;
import java.util.List;
import java.util.Map;

@Mapper
public interface ApprovalMapper {
    int insertInstance(@Param("instanceId") String instanceId, @Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId, @Param("flowKey") String flowKey, @Param("flowVersionId") long flowVersionId, @Param("snapshot") String snapshot);
    int cancelPendingByDocument(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    int countSubmissions(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    int insertStartLog(@Param("organizationId") String organizationId, @Param("instanceId") String instanceId, @Param("type") String type, @Param("documentId") String documentId, @Param("nodeName") String nodeName, @Param("actorId") String actorId, @Param("actorName") String actorName, @Param("actionCode") String actionCode, @Param("actionLabel") String actionLabel);
    int updateTaskStatus(@Param("status") String status, @Param("taskId") String taskId);
    int cancelPendingByInstance(@Param("instanceId") String instanceId);
    int setInstanceStepAndStatus(@Param("step") int step, @Param("status") String status, @Param("instanceId") String instanceId);
    int setInstanceStep(@Param("step") int step, @Param("instanceId") String instanceId);
    int setInstanceStatus(@Param("status") String status, @Param("instanceId") String instanceId);
    int insertTask(@Param("taskId") String taskId, @Param("organizationId") String organizationId, @Param("instanceId") String instanceId, @Param("type") String type, @Param("documentId") String documentId, @Param("stepIndex") int stepIndex, @Param("nodeId") String nodeId, @Param("nodeName") String nodeName, @Param("role") String role, @Param("userId") String userId, @Param("userName") String userName);
    int skipPendingAtStep(@Param("instanceId") String instanceId, @Param("stepIndex") int stepIndex);
    int countPendingAtStep(@Param("instanceId") String instanceId, @Param("stepIndex") int stepIndex);
    int insertLog(@Param("organizationId") String organizationId, @Param("instanceId") String instanceId, @Param("type") String type, @Param("documentId") String documentId, @Param("taskId") String taskId, @Param("stepIndex") int stepIndex, @Param("nodeName") String nodeName, @Param("actorId") String actorId, @Param("actorName") String actorName, @Param("actionCode") String actionCode, @Param("actionLabel") String actionLabel, @Param("opinion") String opinion);
    List<Map<String, Object>> todoRows(@Param("userId") String userId, @Param("organizationId") String organizationId);
    long countTodoRows(@Param("userId") String userId, @Param("organizationId") String organizationId, @Param("documentNo") String documentNo,
                       @Param("businessType") String businessType, @Param("summary") String summary, @Param("applicant") String applicant, @Param("status") String status);
    List<Map<String, Object>> pageTodoRows(@Param("userId") String userId, @Param("organizationId") String organizationId, @Param("documentNo") String documentNo,
                       @Param("businessType") String businessType, @Param("summary") String summary, @Param("applicant") String applicant, @Param("status") String status,
                       @Param("limit") int limit, @Param("offset") long offset);
    List<Map<String, Object>> doneRows(@Param("userId") String userId, @Param("organizationId") String organizationId);
    long countDoneRows(@Param("userId") String userId, @Param("organizationId") String organizationId, @Param("documentNo") String documentNo,
                       @Param("businessType") String businessType, @Param("summary") String summary, @Param("applicant") String applicant, @Param("status") String status);
    List<Map<String, Object>> pageDoneRows(@Param("userId") String userId, @Param("organizationId") String organizationId, @Param("documentNo") String documentNo,
                       @Param("businessType") String businessType, @Param("summary") String summary, @Param("applicant") String applicant, @Param("status") String status,
                       @Param("limit") int limit, @Param("offset") long offset);
    Map<String, Object> findTask(@Param("taskId") String taskId, @Param("type") String type, @Param("documentId") String documentId, @Param("organizationId") String organizationId);
    List<Map<String, Object>> historyRows(@Param("organizationId") String organizationId, @Param("type") String type, @Param("documentId") String documentId);
    List<Map<String, Object>> approvalHistoryRows(@Param("userId") String userId, @Param("organizationId") String organizationId);
    long countHistoryRows(@Param("userId") String userId, @Param("organizationId") String organizationId, @Param("documentNo") String documentNo,
                       @Param("businessType") String businessType, @Param("summary") String summary, @Param("applicant") String applicant, @Param("status") String status);
    List<Map<String, Object>> pageHistoryRows(@Param("userId") String userId, @Param("organizationId") String organizationId, @Param("documentNo") String documentNo,
                       @Param("businessType") String businessType, @Param("summary") String summary, @Param("applicant") String applicant, @Param("status") String status,
                       @Param("limit") int limit, @Param("offset") long offset);
}
