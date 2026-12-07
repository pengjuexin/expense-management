/**
 * Service 使用的审批数据访问接口，由 ApprovalMapperImpl 转发到 XML SQL 映射。
 */
package com.crown.expense.dao.approval;

import java.util.List;
import java.util.Map;

public interface ApprovalMapper {
    int insertInstance(String instanceId, String organizationId,
                       String type, String documentId, String flowKey,
                       long flowVersionId, String snapshot);
    int cancelPendingByDocument(String organizationId, String type, String documentId);
    int countSubmissions(String organizationId, String type, String documentId);
    int insertStartLog(String organizationId, String instanceId,
                       String type, String documentId, String nodeName,
                       String actorId, String actorName,
                       String actionCode, String actionLabel);
    int updateTaskStatus(String status, String taskId);
    int cancelPendingByInstance(String instanceId);
    int setInstanceStepAndStatus(int step, String status, String instanceId);
    int setInstanceStep(int step, String instanceId);
    int setInstanceStatus(String status, String instanceId);
    int insertTask(String taskId, String organizationId,
                   String instanceId, String type, String documentId,
                   int stepIndex, String nodeId, String nodeName,
                   String role, String userId, String userName);
    int skipPendingAtStep(String instanceId, int stepIndex);
    int countPendingAtStep(String instanceId, int stepIndex);
    int insertLog(String organizationId, String instanceId,
                  String type, String documentId, String taskId,
                  int stepIndex, String nodeName, String actorId,
                  String actorName, String actionCode,
                  String actionLabel, String opinion);
    List<Map<String, Object>> todoRows(String userId, String organizationId);
    long countTodoRows(String userId, String organizationId);
    List<Map<String, Object>> pageTodoRows(String userId, String organizationId, int limit, long offset);
    List<Map<String, Object>> doneRows(String userId, String organizationId);
    long countDoneRows(String userId, String organizationId);
    List<Map<String, Object>> pageDoneRows(String userId, String organizationId, int limit, long offset);
    Map<String, Object> findTask(String taskId, String type,
                                String documentId, String organizationId);
    List<Map<String, Object>> historyRows(String organizationId, String type, String documentId);
    List<Map<String, Object>> approvalHistoryRows(String userId, String organizationId);
}
