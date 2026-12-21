/**
 * 业务服务实现：执行业务规则，并通过 Mapper 访问数据。
 */
package com.crown.expense.service.approval.impl;



import java.util.stream.Collectors;
import com.crown.expense.common.Java8Compat;
import com.crown.expense.dao.approval.ApprovalMapper;
import com.crown.expense.common.ApiException;
import com.crown.expense.common.PageResult;
import com.crown.expense.common.Jsons;
import com.crown.expense.pojo.approval.ApprovalStep;
import com.crown.expense.pojo.approval.RoleTaskScope;
import com.crown.expense.pojo.resource.Role;
import com.crown.expense.security.Actor;
import com.crown.expense.service.approval.ApprovalRoleResolver;
import com.crown.expense.service.approval.ApprovalRoleResolver.ScopeContext;
import com.crown.expense.service.approval.ApprovalService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;

import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ApprovalServiceImpl implements ApprovalService {
    private final ApprovalMapper mapper;
    private final Jsons jsons;
    private final ApprovalRoleResolver roleResolver;

    public ApprovalServiceImpl(ApprovalMapper mapper, Jsons jsons, ApprovalRoleResolver roleResolver) {
        this.mapper = mapper;
        this.jsons = jsons;
        this.roleResolver = roleResolver;
    }

    @Override
    public void createInstance(String instanceId, String organizationId, String type, String documentId,
                               String flowKey, long flowVersionId) {
        mapper.insertInstance(instanceId, organizationId, type, documentId, flowKey, flowVersionId);
    }

    /** 用关系化步骤替换实例当前步骤快照。 */
    @Override
    public void replaceSteps(String instanceId, List<ApprovalStep> steps) {
        if (steps.isEmpty()) return;
        mapper.insertSteps(instanceId, steps);
        List<Map<String, Object>> roles = new ArrayList<>();
        List<Map<String, Object>> conditions = new ArrayList<>();
        for (ApprovalStep step : steps) {
            for (ApprovalStep.Role role : step.getRoles()) {
                roles.add(Java8Compat.mapOf("stepId", step.getStepId(), "role", role));
            }
            for (ApprovalStep.Condition condition : step.getConditions()) {
                conditions.add(Java8Compat.mapOf("stepId", step.getStepId(), "condition", condition));
            }
        }
        if (!roles.isEmpty()) mapper.insertStepRoles(roles);
        if (!conditions.isEmpty()) mapper.insertStepConditions(conditions);
    }

    /** 清理单据上一轮审批实例的步骤快照。 */
    @Override
    public void deleteStepsByDocument(String type, String documentId) {
        mapper.deleteStepsByDocument(type, documentId);
    }

    /** 删除单据关联的审批实例、步骤、任务、日志和抄送记录。 */
    @Override
    public void deleteByDocument(String organizationId, String type, String documentId) {
        mapper.deleteStepsByDocument(type, documentId);
        mapper.deleteTasksByDocument(organizationId, type, documentId);
        mapper.deleteLogsByDocument(organizationId, type, documentId);
        mapper.deleteCcsByDocument(organizationId, type, documentId);
        mapper.deleteInstancesByDocument(organizationId, type, documentId);
    }

    /** 查询实例当前步骤快照。 */
    @Override
    public List<ApprovalStep> steps(String instanceId) {
        List<Map<String, Object>> stepRows = mapper.selectStepsByInstance(instanceId);
        return assembleSteps(stepRows);
    }

    /** 批量查询多个实例的步骤快照。 */
    @Override
    public Map<String, List<ApprovalStep>> stepsByInstanceIds(List<String> instanceIds) {
        if (instanceIds == null || instanceIds.isEmpty()) return Java8Compat.mapOf();
        List<Map<String, Object>> stepRows = mapper.selectStepsByInstanceIds(instanceIds);
        if (stepRows.isEmpty()) return Java8Compat.mapOf();
        List<String> stepIds = stepRows.stream().map(row -> string(row, "stepId", "step_id")).collect(Collectors.toList());
        Map<String, ApprovalStep> byStepId = assembleStepMap(stepRows, mapper.selectStepRolesByStepIds(stepIds),
                mapper.selectStepConditionsByStepIds(stepIds));
        Map<String, List<ApprovalStep>> result = new LinkedHashMap<>();
        for (Map<String, Object> row : stepRows) {
            String instanceId = string(row, "instanceId", "instance_id");
            ApprovalStep step = byStepId.get(string(row, "stepId", "step_id"));
            if (step != null) result.computeIfAbsent(instanceId, ignored -> new ArrayList<>()).add(step);
        }
        return result;
    }

    /** 查询单实例步骤并组装角色和条件。 */
    private List<ApprovalStep> assembleSteps(List<Map<String, Object>> stepRows) {
        if (stepRows.isEmpty()) return Java8Compat.listOf();
        List<String> stepIds = stepRows.stream().map(row -> string(row, "stepId", "step_id")).collect(Collectors.toList());
        Map<String, ApprovalStep> byStepId = assembleStepMap(stepRows, mapper.selectStepRolesByStepIds(stepIds),
                mapper.selectStepConditionsByStepIds(stepIds));
        List<ApprovalStep> result = new ArrayList<>();
        for (Map<String, Object> row : stepRows) {
            ApprovalStep step = byStepId.get(string(row, "stepId", "step_id"));
            if (step != null) result.add(step);
        }
        return result;
    }

    private Map<String, ApprovalStep> assembleStepMap(List<Map<String, Object>> stepRows,
                                                      List<Map<String, Object>> roleRows,
                                                      List<Map<String, Object>> conditionRows) {
        Map<String, ApprovalStep> byStepId = new LinkedHashMap<>();
        for (Map<String, Object> row : stepRows) {
            ApprovalStep step = new ApprovalStep();
            step.setStepId(string(row, "stepId", "step_id"));
            step.setStepIndex(number(row, "stepIndex", "step_index").intValue());
            step.setNodeKey(string(row, "nodeKey", "node_key"));
            step.setNodeName(string(row, "nodeName", "node_name"));
            step.setNodeType(string(row, "nodeType", "node_type"));
            step.setSignRule(string(row, "signRule", "sign_rule"));
            step.setConditionLogic(string(row, "conditionLogic", "condition_logic"));
            Object matched = value(row, "conditionMatched", "condition_matched");
            step.setConditionMatched(matched == null ? null : booleanValue(matched));
            step.setSelectedRoleKey(string(row, "selectedRoleKey", "selected_role_key"));
            step.setSelectedRoleName(string(row, "selectedRoleName", "selected_role_name"));
            byStepId.put(step.getStepId(), step);
        }
        for (Map<String, Object> row : roleRows) {
            ApprovalStep step = byStepId.get(string(row, "stepId", "step_id"));
            if (step == null) continue;
            ApprovalStep.Role role = new ApprovalStep.Role();
            role.setRoleKey(string(row, "roleKey", "role_key"));
            role.setRoleName(string(row, "roleName", "role_name_snapshot"));
            role.setRoleKind(string(row, "roleKind", "role_kind"));
            role.setSortOrder(number(row, "sortOrder", "sort_order").intValue());
            step.getRoles().add(role);
        }
        for (Map<String, Object> row : conditionRows) {
            ApprovalStep step = byStepId.get(string(row, "stepId", "step_id"));
            if (step == null) continue;
            ApprovalStep.Condition condition = new ApprovalStep.Condition();
            condition.setFieldCode(string(row, "fieldCode", "field_code"));
            condition.setFieldLabel(string(row, "fieldLabel", "field_label_snapshot"));
            condition.setOperatorCode(string(row, "operatorCode", "operator_code"));
            condition.setCompareValue(string(row, "compareValue", "compare_value"));
            condition.setActualValue(string(row, "actualValue", "actual_value"));
            condition.setMatched(booleanValue(value(row, "matched", "matched")));
            condition.setSortOrder(number(row, "sortOrder", "sort_order").intValue());
            step.getConditions().add(condition);
        }
        return byStepId;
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

    /** 更新任务状态并返回受影响行数，调用方据此判断是否已被其他审批人处理。 */
    @Override
    public int updateTaskStatus(String status, String taskId) { return mapper.updateTaskStatus(status, taskId); }

    /** 行锁锁定审批实例，串行化同一单据的并发审批操作。 */
    @Override
    public String lockInstance(String instanceId) { return mapper.lockInstance(instanceId); }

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

    private List<RoleTaskScope> todoScopes(Actor actor) {
        return roleResolver.taskScopes(roleResolver.context(actor), actor);
    }

    private List<String> actorIds(Actor actor) {
        return roleResolver.actorIds(roleResolver.context(actor), actor);
    }

    /** 批量补齐任务的实例步骤快照，避免逐条查询。 */
    private List<JsonNode> taskRows(List<Map<String, Object>> rows, boolean includeFlow) {
        if (rows.isEmpty()) return Java8Compat.listOf();
        if (!includeFlow) return rows.stream().map(row -> taskRow(row, null)).collect(Collectors.toList());
        List<String> instanceIds = rows.stream()
                .map(row -> string(row, "instanceId", "instance_id"))
                .filter(id -> id != null && !Java8Compat.isBlank(id))
                .distinct()
                .collect(Collectors.toList());
        if (instanceIds.isEmpty()) return rows.stream().map(row -> taskRow(row, null)).collect(Collectors.toList());
        Map<String, List<Map<String, Object>>> stepsByInstance = new LinkedHashMap<>();
        for (Map<String, Object> step : mapper.selectStepsByInstanceIds(instanceIds)) {
            stepsByInstance.computeIfAbsent(string(step, "instanceId", "instance_id"), ignored -> new ArrayList<>()).add(step);
        }
        return rows.stream()
                .map(row -> taskRow(row, stepsByInstance.get(string(row, "instanceId", "instance_id"))))
                .collect(Collectors.toList());
    }

    /** 查询指定审批页；支持待办和已办列表。 */
    @Override
    public PageResult<JsonNode> page(String tab, int pageNum, int pageSize, String documentNo, String businessType,
                                     String summary, String applicant, String status, Actor actor) {
        int safePage = Math.max(1, pageNum);
        int safeSize = Math.min(100, Math.max(1, pageSize));
        long offset = (long) (safePage - 1) * safeSize;
        List<Map<String, Object>> rows;
        if ("todo".equals(tab)) {
            rows = mapper.pageTodoRows(actorIds(actor), actor.organizationId(), todoScopes(actor), documentNo, businessType, summary, applicant, status, safeSize, offset);
        } else if ("done".equals(tab)) {
            rows = mapper.pageDoneRows(actorIds(actor), actor.organizationId(), documentNo, businessType, summary, applicant, status, safeSize, offset);
        } else {
            throw ApiException.badRequest("未知审批列表类型");
        }
        long total = rows.isEmpty() ? 0 : ((Number) rows.get(0).get("totalCount")).longValue();
        rows.forEach(row -> { row.remove("totalCount"); row.remove("total_count"); });
        return new PageResult<>(safePage, safeSize, total, taskRows(rows, "todo".equals(tab)));
    }

    /** 查询单据当前审批实例的流程跟踪信息：步骤快照、待审批任务和按角色动态解析的候选人。 */
    @Override
    public Map<String, Object> tracking(String organizationId, String type, String documentId, Actor actor) {
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, Object> instance = mapper.selectInstanceByDocument(organizationId, type, documentId);
        String instanceId = instance == null ? null : string(instance, "instanceId", "instance_id");
        List<ApprovalStep> steps = instanceId == null || Java8Compat.isBlank(instanceId) ? Java8Compat.listOf() : steps(instanceId);
        ArrayNode flow = approvalFlow(steps);
        ScopeContext context = roleResolver.context(actor);
        List<Role> roles = context.getRoles();
        String documentDepartmentId = roleResolver.documentDepartmentId(organizationId, type, documentId);
        List<Map<String, Object>> pendingRows = mapper.selectPendingTasksByDocument(organizationId, type, documentId);
        ArrayNode pendingTasks = jsons.mapper().createArrayNode();
        Map<Integer, List<String>> pendingNames = new LinkedHashMap<>();
        for (Map<String, Object> row : pendingRows) {
            Number stepIndex = number(row, "stepIndex", "step_index");
            String assignedRole = string(row, "assignedRole", "assigned_role");
            String assignedUserName = string(row, "assignedUserName", "assigned_user_name");
            List<String> candidates = new ArrayList<>(roleResolver.scopedCandidateNames(context, documentDepartmentId, assignedRole));
            if (candidates.isEmpty() && assignedUserName != null && !Java8Compat.isBlank(assignedUserName)) {
                candidates.add(assignedUserName);
            }
            ObjectNode task = pendingTasks.addObject();
            task.put("taskId", string(row, "taskId", "task_id"));
            if (stepIndex != null) task.put("stepIndex", stepIndex.intValue()); else task.putNull("stepIndex");
            task.put("nodeName", string(row, "nodeName", "node_name"));
            task.put("assignedRole", roleResolver.roleDisplayName(roles, assignedRole, assignedRole));
            task.put("assignedRoleKey", assignedRole);
            task.put("assignedUserId", string(row, "assignedUserId", "assigned_user_id"));
            task.put("assignedUserName", assignedUserName);
            ArrayNode candidateArray = task.putArray("candidateNames");
            candidates.forEach(candidateArray::add);
            task.put("arrivedAt", format(value(row, "arrivedAt", "arrived_at")));
            if (stepIndex != null && !candidates.isEmpty()) {
                List<String> names = pendingNames.computeIfAbsent(stepIndex.intValue(), ignored -> new ArrayList<>());
                for (String name : candidates) if (!names.contains(name)) names.add(name);
            }
        }
        // 已到达节点取待办任务角色对应的在职候选人；尚未到达的节点同样按配置角色动态展示完整候选范围。
        for (int i = 0; i < steps.size(); i++) {
            ApprovalStep step = steps.get(i);
            if (i >= flow.size() || !(flow.get(i) instanceof ObjectNode)) continue;
            ObjectNode item = (ObjectNode) flow.get(i);
            ArrayNode approvers = item.putArray("approvers");
            List<String> names = new ArrayList<>();
            List<String> pending = pendingNames.get(step.getStepIndex());
            if (pending != null && !pending.isEmpty()) {
                names.addAll(pending);
            } else {
                for (String name : roleResolver.scopedCandidateNamesForStep(context, documentDepartmentId, step)) {
                    if (name != null && !names.contains(name)) names.add(name);
                }
            }
            names.forEach(approvers::add);
        }
        result.put("flow", flow);
        result.put("pendingTasks", pendingTasks);
        result.put("instanceStatus", instance == null ? null : string(instance, "status", "status"));
        Number currentStep = instance == null ? null : number(instance, "currentStep", "current_step");
        String currentNode = null;
        if (currentStep != null) {
            for (ApprovalStep step : steps) {
                if (step.getStepIndex() == currentStep.intValue()) { currentNode = step.getNodeName(); break; }
            }
        }
        if (currentNode == null && pendingTasks.size() > 0) currentNode = pendingTasks.get(0).path("nodeName").asText(null);
        result.put("currentNode", currentNode);
        return result;
    }

    /** 当前操作者是否可按角色管理范围或历史审批记录查看该单据的审批信息。 */
    @Override
    public boolean hasApprovalAccess(String type, String documentId, Actor actor) {
        if (actor == null || actor.id() == null || Java8Compat.isBlank(actor.id())) return false;
        String organizationId = actor.organizationId();
        ScopeContext context = roleResolver.context(actor);
        List<String> actorIds = roleResolver.actorIds(context, actor);
        List<Map<String, Object>> accessRows = mapper.selectAccessContext(organizationId, type, documentId, actorIds);
        if (accessRows.isEmpty()) return false;
        if (booleanValue(value(accessRows.get(0), "directAccess", "direct_access"))) return true;
        List<String> taskRoles = accessRows.stream().map(row -> string(row, "assignedRole", "assigned_role"))
                .filter(role -> role != null && !Java8Compat.isBlank(role)).distinct().collect(Collectors.toList());
        if (taskRoles == null || taskRoles.isEmpty()) return false;
        String documentDepartmentId = roleResolver.documentDepartmentId(organizationId, type, documentId);
        for (String role : taskRoles) {
            if (role == null || Java8Compat.isBlank(role)) continue;
            if (roleResolver.hasScopedMember(context, actor, documentDepartmentId, role)) return true;
        }
        return false;
    }

    /** 执行业务处理；关键参数：record、实例步骤。 */
    private JsonNode taskRow(Map<String, Object> record, List<Map<String, Object>> steps) {
        ObjectNode row = documentRow(record);
        put(row, "taskId", value(record, "taskId", "task_id"));
        putIfPresent(row, "stepIndex", record, "stepIndex", "step_index");
        put(row, "nodeCode", value(record, "currentNode", "current_node"));
        Object assignedRoleName = value(record, "assignedRoleName", "assigned_role_name");
        if (assignedRoleName != null && !Java8Compat.isBlank(assignedRoleName.toString())) row.put("assignedRole", assignedRoleName.toString());
        else putIfPresent(row, "assignedRole", record, "assignedRole", "assigned_role");
        putIfPresent(row, "action", record, "actionLabel", "action_label");
        if (has(record, "handledAt", "handled_at") && value(record, "handledAt", "handled_at") != null)
            put(row, "handledAt", format(value(record, "handledAt", "handled_at")));
        putIfPresent(row, "currentNodeAt", record, "arrivedAt", "arrived_at");
        Object assignedName = value(record, "assignedUserName", "assigned_user_name");
        if (assignedName != null) { row.put("assigneeName", assignedName.toString()); row.set("assigneeNames", jsons.mapper().createArrayNode().add(assignedName.toString())); }
        if (steps != null && !steps.isEmpty()) {
            ArrayNode flow = row.putArray("approvalFlow");
            for (Map<String, Object> step : steps) {
                ObjectNode item = flow.addObject();
                Number stepIndex = number(step, "stepIndex", "step_index");
                if (stepIndex != null) item.put("stepIndex", stepIndex.intValue());
                item.put("id", string(step, "nodeKey", "node_key"));
                item.put("name", string(step, "nodeName", "node_name"));
            }
        }
        return row;
    }

    /** 把关系化步骤还原成前端沿用过的 approvalFlow 数组结构。 */
    private ArrayNode approvalFlow(List<ApprovalStep> steps) {
        ArrayNode flow = jsons.mapper().createArrayNode();
        for (ApprovalStep step : steps) {
            ObjectNode item = flow.addObject();
            item.put("stepIndex", step.getStepIndex());
            item.put("id", step.getNodeKey());
            item.put("name", step.getNodeName());
            item.put("type", step.getNodeType() == null ? null : step.getNodeType().toLowerCase());
            if ("SIGN".equalsIgnoreCase(step.getNodeType())) {
                item.put("rule", step.getSignRule());
                ArrayNode roleNames = item.putArray("roles");
                for (ApprovalStep.Role role : step.getRoles()) roleNames.add(role.getRoleName());
            } else {
                item.put("role", step.getSelectedRoleName());
            }
            if ("CONDITION".equalsIgnoreCase(step.getNodeType()) && step.getConditionMatched() != null) {
                item.put("matched", step.getConditionMatched());
            }
        }
        return flow;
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
        if (amount instanceof BigDecimal) row.put("totalAmount", (BigDecimal) amount);
        else row.putNull("totalAmount");
        Object createdAt = value(record, "createdAt", "created_at");
        if (createdAt != null) put(row, "createdAt", format(createdAt));
        Object submittedAt = value(record, "submittedAt", "submitted_at");
        if (submittedAt != null) put(row, "submittedAt", format(submittedAt));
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
        return found instanceof Number ? (Number) found : null;
    }

    /** 数据库布尔列兼容 Boolean、0/1 和字符串。 */
    private boolean booleanValue(Object value) {
        if (value == null) return false;
        return Boolean.parseBoolean(value.toString()) || "1".equals(value.toString());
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
        java.time.LocalDateTime time;
        if (value instanceof java.sql.Timestamp) time = ((java.sql.Timestamp) value).toLocalDateTime();
        else if (value instanceof java.time.LocalDateTime) time = (java.time.LocalDateTime) value;
        else if (value instanceof java.util.Date) time = java.time.LocalDateTime.ofInstant(((java.util.Date) value).toInstant(), java.time.ZoneId.systemDefault());
        else time = java.time.LocalDateTime.parse(value.toString().replace(' ', 'T'));
        return time.format(DateTimeFormatter.ofPattern(pattern));
    }
}
