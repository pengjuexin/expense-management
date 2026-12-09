/**
 * 业务服务实现：执行业务规则，并通过 Mapper 访问数据。
 */
package com.crown.expense.service.approval.impl;

import com.crown.expense.dao.approval.ApprovalMapper;
import com.crown.expense.common.ApiException;
import com.crown.expense.common.PageResult;
import com.crown.expense.common.Jsons;
import com.crown.expense.security.Actor;
import com.crown.expense.service.approval.ApprovalService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class ApprovalServiceImpl implements ApprovalService {
    private final ApprovalMapper mapper;
    private final Jsons jsons;

    public ApprovalServiceImpl(ApprovalMapper mapper, Jsons jsons) {
        this.mapper = mapper;
        this.jsons = jsons;
    }

    @Override
    public void createInstance(String instanceId, String organizationId, String type, String documentId,
                               String flowKey, long flowVersionId, String snapshot) {
        mapper.insertInstance(instanceId, organizationId, type, documentId, flowKey, flowVersionId, snapshot);
    }

    /** 执行业务处理；关键参数：organizationId、type、documentId。 */
    @Override
    public void cancelPendingByDocument(String organizationId, String type, String documentId) {
        mapper.cancelPendingByDocument(organizationId, type, documentId);
    }

    /** 执行业务处理；关键参数：organizationId、type、documentId。 */
    @Override
    public int countSubmissions(String organizationId, String type, String documentId) {
        return mapper.countSubmissions(organizationId, type, documentId);
    }

    @Override
    public void insertStartLog(String organizationId, String instanceId, String type, String documentId,
                               String nodeName, String actorId, String actorName, String actionCode, String actionLabel) {
        mapper.insertStartLog(organizationId, instanceId, type, documentId, nodeName, actorId, actorName, actionCode, actionLabel);
    }

    /** 查询数据；关键参数：taskId、type、documentId、organizationId。 */
    @Override
    public Map<String, Object> findTask(String taskId, String type, String documentId, String organizationId) {
        return mapper.findTask(taskId, type, documentId, organizationId);
    }

    /** 更新数据；关键参数：status、taskId。 */
    @Override
    public void updateTaskStatus(String status, String taskId) { mapper.updateTaskStatus(status, taskId); }

    /** 执行业务处理；关键参数：instanceId。 */
    @Override
    public void cancelPendingByInstance(String instanceId) { mapper.cancelPendingByInstance(instanceId); }

    /** 执行业务处理；关键参数：step、status、instanceId。 */
    @Override
    public void setInstanceStepAndStatus(int step, String status, String instanceId) { mapper.setInstanceStepAndStatus(step, status, instanceId); }

    /** 执行业务处理；关键参数：status、instanceId。 */
    @Override
    public void setInstanceStatus(String status, String instanceId) { mapper.setInstanceStatus(status, instanceId); }

    /** 执行业务处理；关键参数：step、instanceId。 */
    @Override
    public void setInstanceStep(int step, String instanceId) { mapper.setInstanceStep(step, instanceId); }

    @Override
    public void createTask(String taskId, String organizationId, String instanceId, String type, String documentId,
                           int stepIndex, String nodeId, String nodeName, String role, String userId, String userName) {
        mapper.insertTask(taskId, organizationId, instanceId, type, documentId, stepIndex, nodeId, nodeName, role, userId, userName);
    }

    /** 执行业务处理；关键参数：instanceId、stepIndex。 */
    @Override
    public void skipPendingAtStep(String instanceId, int stepIndex) { mapper.skipPendingAtStep(instanceId, stepIndex); }

    /** 执行业务处理；关键参数：instanceId、stepIndex。 */
    @Override
    public int countPendingAtStep(String instanceId, int stepIndex) { return mapper.countPendingAtStep(instanceId, stepIndex); }

    @Override
    public void insertLog(String organizationId, String instanceId, String type, String documentId, String taskId,
                          int stepIndex, String nodeName, String actorId, String actorName, String actionCode,
                          String actionLabel, String opinion) {
        mapper.insertLog(organizationId, instanceId, type, documentId, taskId, stepIndex, nodeName, actorId, actorName, actionCode, actionLabel, opinion);
    }

    /** 查询数据；关键参数：tab、actor。 */
    @Override
    public List<JsonNode> list(String tab, Actor actor) {
        return switch (tab) {
            case "todo" -> mapper.todoRows(actor.id(), actor.organizationId()).stream().map(this::taskRow).toList();
            case "done" -> mapper.doneRows(actor.id(), actor.organizationId()).stream().map(this::taskRow).toList();
            case "history" -> approvalHistory(actor);
            default -> throw ApiException.badRequest("未知审批列表类型");
        };
    }

    /** 查询指定审批页；支持待办和已办列表。 */
    @Override
    public PageResult<JsonNode> page(String tab, int pageNum, int pageSize, String documentNo, String businessType,
                                     String summary, String applicant, String status, Actor actor) {
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        long offset = (long) (safePage - 1) * safeSize;
        List<Map<String, Object>> rows;
        long total;
        if ("todo".equals(tab)) {
            total = mapper.countTodoRows(actor.id(), actor.organizationId(), documentNo, businessType, summary, applicant, status);
            rows = mapper.pageTodoRows(actor.id(), actor.organizationId(), documentNo, businessType, summary, applicant, status, safeSize, offset);
        } else if ("done".equals(tab)) {
            total = mapper.countDoneRows(actor.id(), actor.organizationId(), documentNo, businessType, summary, applicant, status);
            rows = mapper.pageDoneRows(actor.id(), actor.organizationId(), documentNo, businessType, summary, applicant, status, safeSize, offset);
        } else if ("history".equals(tab)) {
            total = mapper.countHistoryRows(actor.id(), actor.organizationId(), documentNo, businessType, summary, applicant, status);
            rows = mapper.pageHistoryRows(actor.id(), actor.organizationId(), documentNo, businessType, summary, applicant, status, safeSize, offset);
        } else {
            throw ApiException.badRequest("未知审批列表类型");
        }
        return new PageResult<>(safePage, safeSize, total, rows.stream().map(this::taskRow).toList());
    }

    /** 执行业务处理；关键参数：actor。 */
    private List<JsonNode> approvalHistory(Actor actor) {
        return mapper.approvalHistoryRows(actor.id(), actor.organizationId()).stream().map(this::taskRow).toList();
    }

    /** 执行业务处理；关键参数：actor。 */
    @Override
    public List<JsonNode> todos(Actor actor) { return list("todo", actor); }

    /** 执行业务处理；关键参数：type、id、actor。 */
    @Override
    public List<JsonNode> history(String type, String id, Actor actor) {
        return mapper.historyRows(actor.organizationId(), type, id).stream().map(this::historyRow).toList();
    }

    /** 执行业务处理；关键参数：String、record。 */
    private JsonNode taskRow(Map<String, Object> record) {
        ObjectNode row = documentRow(record);
        put(row, "taskId", value(record, "taskId", "task_id"));
        put(row, "nodeCode", value(record, "currentNode", "current_node"));
        putIfPresent(row, "assignedRole", record, "assignedRole", "assigned_role");
        putIfPresent(row, "action", record, "actionLabel", "action_label");
        if (has(record, "handledAt", "handled_at") && value(record, "handledAt", "handled_at") != null)
            put(row, "handledAt", format(value(record, "handledAt", "handled_at")));
        putIfPresent(row, "currentNodeAt", record, "arrivedAt", "arrived_at");
        Object assignedName = value(record, "assignedUserName", "assigned_user_name");
        if (assignedName != null) { row.put("assigneeName", assignedName.toString()); row.set("assigneeNames", jsons.mapper().createArrayNode().add(assignedName.toString())); }
        Object snapshot = value(record, "flowSnapshot", "flow_snapshot");
        if (snapshot != null) {
            JsonNode flow = jsons.parse(snapshot.toString());
            if (flow.path("steps").isArray()) row.set("approvalFlow", flow.path("steps").deepCopy());
        }
        return row;
    }

    /** 执行业务处理；关键参数：String、record。 */
    private ObjectNode documentRow(Map<String, Object> record) {
        ObjectNode row = jsons.mapper().createObjectNode();
        String id = string(record, "documentId", "document_id");
        row.put("id", id); row.put("documentId", id);
        put(row, "documentNo", value(record, "documentNo", "document_no"));
        put(row, "documentType", value(record, "documentType", "document_type"));
        put(row, "formId", value(record, "formId", "form_id"));
        put(row, "businessTypeId", value(record, "businessTypeId", "business_type_id"));
        Number version = number(record, "formVersionId", "form_version_id");
        row.put("formVersionId", version == null ? 0L : version.longValue());
        put(row, "documentTypeName", value(record, "documentTypeName", "document_type_name"));
        put(row, "summary", value(record, "summary", "summary"));
        put(row, "status", value(record, "status", "status"));
        put(row, "accountSetCode", value(record, "accountSetCode", "account_set_code"));
        put(row, "applicantId", value(record, "applicantId", "applicant_id"));
        put(row, "applicantName", value(record, "applicantName", "applicant_name"));
        put(row, "department", value(record, "department", "department"));
        Object amount = value(record, "totalAmount", "total_amount");
        if (amount instanceof BigDecimal decimal) row.put("totalAmount", decimal);
        else row.putNull("totalAmount");
        Object formData = value(record, "formData", "form_data");
        if (formData != null) row.set("formData", jsons.parse(formData.toString()));
        Object createdAt = value(record, "createdAt", "created_at");
        if (createdAt != null) put(row, "createdAt", format(createdAt));
        Object submittedAt = value(record, "submittedAt", "submitted_at");
        if (submittedAt != null) put(row, "submittedAt", format(submittedAt));
        return row;
    }

    /** 执行业务处理；关键参数：String、record。 */
    private JsonNode historyRow(Map<String, Object> record) {
        ObjectNode row = jsons.mapper().createObjectNode();
        Number id = number(record, "logId", "log_id");
        if (id != null) row.put("id", id.longValue());
        put(row, "nodeCode", value(record, "nodeName", "node_name"));
        put(row, "actorId", value(record, "actorId", "actor_id"));
        put(row, "actorName", value(record, "actorName", "actor_name"));
        put(row, "actionCode", value(record, "actionCode", "action_code"));
        put(row, "actionName", value(record, "actionLabel", "action_label"));
        put(row, "opinion", value(record, "opinion", "opinion"));
        put(row, "createdAt", format(value(record, "createdAt", "created_at"), "yyyy-MM-dd HH:mm"));
        return row;
    }

    /** 执行业务处理；关键参数：String、map、camel、snake。 */
    private Object value(Map<String, Object> map, String camel, String snake) {
        Object found = map.get(camel);
        return found != null || map.containsKey(camel) ? found : map.get(snake);
    }

    /** 执行业务处理；关键参数：String、map、camel、snake。 */
    private boolean has(Map<String, Object> map, String camel, String snake) {
        return map.containsKey(camel) || map.containsKey(snake);
    }

    /** 执行业务处理；关键参数：target、field、String、record、camel、snake。 */
    private void putIfPresent(ObjectNode target, String field, Map<String, Object> record, String camel, String snake) {
        if (has(record, camel, snake)) put(target, field, value(record, camel, snake));
    }

    /** 执行业务处理；关键参数：String、map、camel、snake。 */
    private String string(Map<String, Object> map, String camel, String snake) {
        Object found = value(map, camel, snake);
        return found == null ? null : found.toString();
    }

    /** 执行业务处理；关键参数：String、map、camel、snake。 */
    private Number number(Map<String, Object> map, String camel, String snake) {
        Object found = value(map, camel, snake);
        return found instanceof Number number ? number : null;
    }

    /** 执行业务处理；关键参数：target、field、value。 */
    private void put(ObjectNode target, String field, Object value) {
        target.put(field, value == null ? null : value.toString());
    }

    /** 执行业务处理；关键参数：value。 */
    private String format(Object value) { return format(value, "yyyy-MM-dd HH:mm:ss"); }

    /** 执行业务处理；关键参数：value、pattern。 */
    private String format(Object value, String pattern) {
        if (value == null) return null;
        java.time.LocalDateTime time = value instanceof java.sql.Timestamp timestamp ? timestamp.toLocalDateTime()
                : value instanceof java.time.LocalDateTime local ? local
                : value instanceof java.util.Date date ? java.time.LocalDateTime.ofInstant(date.toInstant(), java.time.ZoneId.systemDefault())
                : java.time.LocalDateTime.parse(value.toString().replace(' ', 'T'));
        return time.format(DateTimeFormatter.ofPattern(pattern));
    }
}
