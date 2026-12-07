package com.crown.expense.dao.approval;

import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Repository;

/** 审批 Mapper 单例实现：将数据库访问请求转给 SQL Mapper。 */
@Repository
public class ApprovalMapperImpl implements ApprovalMapper {
    private final ApprovalSqlMapper sqlMapper;

    public ApprovalMapperImpl(ApprovalSqlMapper sqlMapper) {
        this.sqlMapper = sqlMapper;
    }

    @Override
    public int insertInstance(String instanceId, String organizationId,
                       String type, String documentId, String flowKey,
                       long flowVersionId, String snapshot) {
        return sqlMapper.insertInstance(instanceId, organizationId, type, documentId, flowKey, flowVersionId, snapshot);
    }

    @Override
    public int cancelPendingByDocument(String organizationId, String type, String documentId) {
        return sqlMapper.cancelPendingByDocument(organizationId, type, documentId);
    }

    @Override
    public int countSubmissions(String organizationId, String type, String documentId) {
        return sqlMapper.countSubmissions(organizationId, type, documentId);
    }

    @Override
    public int insertStartLog(String organizationId, String instanceId,
                       String type, String documentId, String nodeName,
                       String actorId, String actorName,
                       String actionCode, String actionLabel) {
        return sqlMapper.insertStartLog(organizationId, instanceId, type, documentId, nodeName, actorId, actorName, actionCode, actionLabel);
    }

    @Override
    public int updateTaskStatus(String status, String taskId) {
        return sqlMapper.updateTaskStatus(status, taskId);
    }

    @Override
    public int cancelPendingByInstance(String instanceId) {
        return sqlMapper.cancelPendingByInstance(instanceId);
    }

    @Override
    public int setInstanceStepAndStatus(int step, String status, String instanceId) {
        return sqlMapper.setInstanceStepAndStatus(step, status, instanceId);
    }

    @Override
    public int setInstanceStep(int step, String instanceId) {
        return sqlMapper.setInstanceStep(step, instanceId);
    }

    @Override
    public int setInstanceStatus(String status, String instanceId) {
        return sqlMapper.setInstanceStatus(status, instanceId);
    }

    @Override
    public int insertTask(String taskId, String organizationId,
                   String instanceId, String type, String documentId,
                   int stepIndex, String nodeId, String nodeName,
                   String role, String userId, String userName) {
        return sqlMapper.insertTask(taskId, organizationId, instanceId, type, documentId, stepIndex, nodeId, nodeName, role, userId, userName);
    }

    @Override
    public int skipPendingAtStep(String instanceId, int stepIndex) {
        return sqlMapper.skipPendingAtStep(instanceId, stepIndex);
    }

    @Override
    public int countPendingAtStep(String instanceId, int stepIndex) {
        return sqlMapper.countPendingAtStep(instanceId, stepIndex);
    }

    @Override
    public int insertLog(String organizationId, String instanceId,
                  String type, String documentId, String taskId,
                  int stepIndex, String nodeName, String actorId,
                  String actorName, String actionCode,
                  String actionLabel, String opinion) {
        return sqlMapper.insertLog(organizationId, instanceId, type, documentId, taskId, stepIndex, nodeName, actorId, actorName, actionCode, actionLabel, opinion);
    }

    @Override
    public List<Map<String, Object>> todoRows(String userId, String organizationId) {
        return sqlMapper.todoRows(userId, organizationId);
    }

    @Override
    public long countTodoRows(String userId, String organizationId) {
        return sqlMapper.countTodoRows(userId, organizationId);
    }

    @Override
    public List<Map<String, Object>> pageTodoRows(String userId, String organizationId, int limit, long offset) {
        return sqlMapper.pageTodoRows(userId, organizationId, limit, offset);
    }

    @Override
    public List<Map<String, Object>> doneRows(String userId, String organizationId) {
        return sqlMapper.doneRows(userId, organizationId);
    }

    @Override
    public long countDoneRows(String userId, String organizationId) {
        return sqlMapper.countDoneRows(userId, organizationId);
    }

    @Override
    public List<Map<String, Object>> pageDoneRows(String userId, String organizationId, int limit, long offset) {
        return sqlMapper.pageDoneRows(userId, organizationId, limit, offset);
    }

    @Override
    public Map<String, Object> findTask(String taskId, String type,
                                String documentId, String organizationId) {
        return sqlMapper.findTask(taskId, type, documentId, organizationId);
    }

    @Override
    public List<Map<String, Object>> historyRows(String organizationId, String type, String documentId) {
        return sqlMapper.historyRows(organizationId, type, documentId);
    }

    @Override
    public List<Map<String, Object>> approvalHistoryRows(String userId, String organizationId) {
        return sqlMapper.approvalHistoryRows(userId, organizationId);
    }
}
