/**
 * 审批请求流程编排和状态流转。
 */
package com.crown.expense.service.approval.workflow;

import com.crown.expense.service.approval.ApprovalService;
import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.pojo.approval.ApprovalStep;
import com.crown.expense.pojo.resource.Role;
import com.crown.expense.pojo.resource.RoleMember;
import com.crown.expense.service.config.ConfigService;
import com.crown.expense.service.resource.RoleService;
import com.crown.expense.service.document.DocumentService;
import com.crown.expense.service.finance.FinanceService;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Coordinates approval workflow transactions across the approval, document, and finance domains. */
@Service
public class ApprovalWorkflowServiceImpl implements ApprovalWorkflowService {
    private static final Logger log = LoggerFactory.getLogger(ApprovalWorkflowServiceImpl.class);
    private final ApprovalService queries;
    private final Jsons jsons;
    private final ConfigService configs;
    private final DocumentService documents;
    private final RoleService roles;
    private final FinanceService finance;
    private final boolean developmentHeaders;

    public ApprovalWorkflowServiceImpl(ApprovalService queries, Jsons jsons, ConfigService configs,
                           DocumentService documents, RoleService roles, FinanceService finance,
                           @Value("${app.auth.allow-development-headers:false}") boolean developmentHeaders) {
        this.queries = queries;
        this.jsons = jsons;
        this.configs = configs;
        this.documents = documents;
        this.roles = roles;
        this.finance = finance;
        this.developmentHeaders = developmentHeaders;
    }

    /** 查询数据；关键参数：tab、actor。 */
    public List<JsonNode> list(String tab, Actor actor) { return queries.list(tab, actor); }
    public com.crown.expense.common.PageResult<JsonNode> page(String tab, int pageNum, int pageSize, String documentNo,
            String businessType, String summary, String applicant, String status, Actor actor) {
        return queries.page(tab, pageNum, pageSize, documentNo, businessType, summary, applicant, status, actor);
    }
    @Transactional
    /** 执行业务处理；关键参数：type、documentId、actor。 */
    public void start(String type, String documentId, JsonNode document, Actor actor) {
        JsonNode flow = configs.flow(document.path("formId").asText(document.path("businessTypeId").asText(type)));
        List<ApprovalStep> steps = buildSteps(flow.path("nodes"), document);
        if (steps.isEmpty()) throw ApiException.conflict("审批流程没有可执行的审批节点");
        String instanceId = UUID.randomUUID().toString();
        // 重新提交会替换实例标识，先清掉该单据上一轮的步骤快照。
        queries.deleteStepsByDocument(type, documentId);
        queries.createInstance(instanceId, actor.organizationId(), type, documentId,
                flow.path("id").asText(document.path("formId").asText(type)), jsons.number(flow, "flowVersionId", 1));
        queries.replaceSteps(instanceId, steps);
        queries.cancelPendingByDocument(actor.organizationId(), type, documentId);
        Integer previousSubmissions = queries.countSubmissions(actor.organizationId(), type, documentId);
        String submitCode = Boolean.TRUE.equals(document.path("changeRequest").asBoolean(false)) ? "CHANGE"
                : previousSubmissions != null && previousSubmissions > 0 ? "RESUBMIT" : "SUBMIT";
        String submitLabel = "CHANGE".equals(submitCode) ? "发起变更" : "RESUBMIT".equals(submitCode) ? "重新提交" : "提交申请";
        String startNodeName = "提单人";
        for (JsonNode node : flow.path("nodes")) {
            if ("start".equals(node.path("type").asText())) {
                startNodeName = node.path("name").asText("提单人");
                break;
            }
        }
        queries.insertStartLog(actor.organizationId(), instanceId, type, documentId, startNodeName, actor.id(), actor.name(), submitCode, submitLabel);
        log.info("发起审批 type={} documentId={} instanceId={} steps={} actor={}", type, documentId, instanceId, steps.size(), actor.id());
        createTasks(instanceId, type, documentId, 0, steps.get(0), actor);
    }
    @Transactional
    /** 执行业务处理；关键参数：type、id、body、actor。 */
    public JsonNode act(String type, String id, JsonNode body, Actor actor) {
        documents.table(type);
        String taskId = body.path("taskId").asText("");
        String action = body.path("actionCode").asText("").toUpperCase();
        if (!List.of("APPROVE", "RETURN").contains(action)) throw ApiException.badRequest("不支持的审批操作");
        Map<String, Object> state = queries.findTask(taskId, type, id, actor.organizationId());
        List<TaskState> states = state == null ? List.of() : List.of(new TaskState(
                string(state, "taskId", "task_id"), string(state, "instanceId", "instance_id"),
                number(state, "stepIndex", "step_index").intValue(), string(state, "nodeName", "node_name"),
                string(state, "assignedUserId", "assigned_user_id"), string(state, "assignedRole", "assigned_role"),
                string(state, "taskStatus", "task_status")));
        if (states.isEmpty()) throw ApiException.notFound("审批任务不存在");
        TaskState task = states.get(0);
        if (!"PENDING".equals(task.status())) throw ApiException.conflict("该审批任务已处理");
        if (task.assignedUserId() != null && !actor.id().equals(task.assignedUserId())) throw new ApiException(HttpStatus.FORBIDDEN, "当前用户无权处理此审批任务");
        log.info("审批操作 action={} taskId={} nodeName={} type={} documentId={} actor={}", action, taskId, task.nodeName(), type, id, actor.id());
        String opinion = body.path("opinion").asText("").trim();
        if ("RETURN".equals(action) && opinion.isBlank()) throw ApiException.badRequest("退回必须填写审批意见");
        List<ApprovalStep> steps = queries.steps(task.instanceId());
        if (steps.isEmpty()) throw ApiException.conflict("审批流程步骤快照不存在");
        ApprovalStep currentStep = findStep(steps, task.stepIndex());
        if (currentStep == null) throw ApiException.conflict("审批流程步骤不存在");
        String actionLabel = "APPROVE".equals(action) ? "通过" : "退回";
        queries.updateTaskStatus("APPROVE".equals(action) ? "APPROVED" : "RETURNED", taskId);
        insertLog(task, type, id, actor, action, actionLabel, opinion);

        if ("RETURN".equals(action)) {
            String returnTo = body.path("returnTo").asText("start");
            if ("node".equals(returnTo)) {
                String returnNode = body.path("returnNode").asText("");
                int target = findStep(steps, returnNode);
                if (target < 0) throw ApiException.badRequest("退回节点不存在");
                if (target >= task.stepIndex()) throw ApiException.badRequest("只能退回当前审批节点之前的节点");
                queries.cancelPendingByInstance(task.instanceId());
                queries.setInstanceStepAndStatus(target, "ACTIVE", task.instanceId());
                createTasks(task.instanceId(), type, id, target, steps.get(target), actor);
                documents.updateApprovalStatus(type, id, actor.organizationId(), "PENDING_APPROVAL");
            } else {
                queries.cancelPendingByInstance(task.instanceId());
                finance.releaseInvoices(type, id, actor);
                documents.updateApprovalStatus(type, id, actor.organizationId(), type.equals("PREAPPROVAL") && documents.latestPendingChange(type, id) != null ? "EFFECTIVE" : "RETURNED");
                queries.setInstanceStatus("RETURNED", task.instanceId());
                if (documents.latestPendingChange(type, id) != null) documents.resolvePendingChange(type, id, false);
            }
            return documents.findRaw(type, id);
        }

        boolean stepComplete = stepComplete(task.instanceId(), task.stepIndex(), currentStep);
        if (!stepComplete) return documents.findRaw(type, id);
        int nextIndex = task.stepIndex() + 1;
        if (nextIndex >= steps.size()) {
            documents.updateApprovalStatus(type, id, actor.organizationId(), type.equals("PREAPPROVAL") ? "EFFECTIVE" : "APPROVED");
            queries.setInstanceStatus("COMPLETED", task.instanceId());
            if (documents.latestPendingChange(type, id) != null) documents.resolvePendingChange(type, id, true);
            if (!"PREAPPROVAL".equalsIgnoreCase(type)) {
                finance.generateForApprovedDocument(type, id, body.path("paymentMethodId").asText(""), actor);
            }
        } else {
            queries.setInstanceStep(nextIndex, task.instanceId());
            createTasks(task.instanceId(), type, id, nextIndex, steps.get(nextIndex), actor);
        }
        return documents.findRaw(type, id);
    }
    /** 执行业务处理；关键参数：nodes、document。 */
    private List<ApprovalStep> buildSteps(JsonNode nodes, JsonNode document) {
        List<ApprovalStep> result = new ArrayList<>();
        for (JsonNode node : nodes) {
            String type = node.path("type").asText();
            if ("start".equals(type) || "end".equals(type)) continue;
            ApprovalStep step = new ApprovalStep();
            step.setStepId(UUID.randomUUID().toString());
            step.setStepIndex(result.size());
            step.setNodeKey(node.path("id").asText(step.getStepId()));
            step.setNodeName(node.path("name").asText("审批节点"));
            if ("approver".equals(type)) {
                step.setNodeType("APPROVER");
                String roleName = node.path("role").asText("");
                String roleKey = node.path("roleKey").asText(roleName);
                if (roleName.isBlank()) roleName = roleKey;
                if (roleKey.isBlank()) throw ApiException.conflict("审批节点未配置角色：" + step.getNodeName());
                step.setSelectedRoleKey(roleKey);
                step.setSelectedRoleName(roleName);
                step.getRoles().add(new ApprovalStep.Role(roleKey, roleName, "APPROVER", 0));
            } else if ("sign".equals(type)) {
                step.setNodeType("SIGN");
                step.setSignRule(node.path("rule").asText("all"));
                JsonNode signRoles = node.path("roles");
                JsonNode signRoleKeys = node.path("roleKeys");
                if (signRoles.isArray()) {
                    int index = 0;
                    for (int i = 0; i < signRoles.size(); i++) {
                        String roleName = signRoles.get(i).asText("");
                        if (roleName.isBlank()) continue;
                        String roleKey = i < signRoleKeys.size() ? signRoleKeys.get(i).asText(roleName) : roleName;
                        if (roleKey.isBlank()) roleKey = roleName;
                        step.getRoles().add(new ApprovalStep.Role(roleKey, roleName, "SIGN", index++));
                    }
                }
                if (step.getRoles().isEmpty()) throw ApiException.conflict("会签节点未配置角色：" + step.getNodeName());
            } else if ("condition".equals(type)) {
                step.setNodeType("CONDITION");
                step.setConditionLogic(node.path("logic").asText("AND"));
                boolean matched = evaluate(node, document);
                step.setConditionMatched(matched);
                String roleName = node.path(matched ? "yesRole" : "noRole").asText("");
                String roleKey = node.path(matched ? "yesRoleKey" : "noRoleKey").asText(roleName);
                if (roleName.isBlank()) roleName = roleKey;
                step.setSelectedRoleKey(roleKey);
                step.setSelectedRoleName(roleName);
                step.getRoles().add(new ApprovalStep.Role(roleKey, roleName, matched ? "YES" : "NO", 0));
                step.getConditions().addAll(conditionSnapshots(node, document));
            } else continue;
            result.add(step);
        }
        return result;
    }

    /** 执行业务处理；关键参数：conditionNode、document。 */
    private boolean evaluate(JsonNode conditionNode, JsonNode document) {
        JsonNode conditions = conditionNode.path("conditions");
        if (!conditions.isArray() || conditions.isEmpty()) return true;
        boolean or = "OR".equalsIgnoreCase(conditionNode.path("logic").asText("AND"));
        boolean result = !or;
        for (JsonNode condition : conditions) {
            String field = condition.path("field").asText(); String operator = condition.path("operator").asText(); String expected = condition.path("value").asText();
            boolean one = compare(actualValue(field, document), expected, operator);
            result = or ? result || one : result && one;
        }
        return result;
    }

    /** 条件字段取值：金额/部门/账套固定字段优先，其余取表单值。 */
    private String actualValue(String field, JsonNode document) {
        JsonNode form = document.path("formData");
        return switch (field) {
            case "金额" -> document.path("totalAmount").asText("0");
            case "所属部门" -> document.path("department").asText("");
            case "账套" -> document.path("accountSetCode").asText("");
            case "费用类型" -> form.path("feeType").asText(form.path("businessTypeName").asText(""));
            default -> form.path(field).asText("");
        };
    }

    /** 把条件节点中的每条判断落成快照，便于审计。 */
    private List<ApprovalStep.Condition> conditionSnapshots(JsonNode conditionNode, JsonNode document) {
        List<ApprovalStep.Condition> result = new ArrayList<>();
        JsonNode conditions = conditionNode.path("conditions");
        if (!conditions.isArray()) return result;
        int index = 0;
        for (JsonNode condition : conditions) {
            String field = condition.path("field").asText();
            String operator = condition.path("operator").asText();
            String expected = condition.path("value").asText();
            String actual = actualValue(field, document);
            ApprovalStep.Condition snapshot = new ApprovalStep.Condition();
            snapshot.setFieldCode(field);
            snapshot.setFieldLabel(field);
            snapshot.setOperatorCode(operator);
            snapshot.setCompareValue(expected);
            snapshot.setActualValue(actual);
            snapshot.setMatched(compare(actual, expected, operator));
            snapshot.setSortOrder(index++);
            result.add(snapshot);
        }
        return result;
    }

    /** 执行业务处理；关键参数：actual、expected、operator。 */
    private boolean compare(String actual, String expected, String operator) {
        if (operator.contains("大于") || operator.contains("小于")) {
            try {
                int compared = new BigDecimal(actual.replace(",", "")).compareTo(new BigDecimal(expected.replace(",", "")));
                return operator.contains("大于") ? (operator.contains("等于") ? compared >= 0 : compared > 0) : (operator.contains("等于") ? compared <= 0 : compared < 0);
            } catch (NumberFormatException ignored) { return false; }
        }
        if (operator.contains("不等于")) return !actual.equalsIgnoreCase(expected);
        if (operator.contains("包含")) return actual.contains(expected);
        return actual.equalsIgnoreCase(expected);
    }

    /** 创建或保存数据；关键参数：instanceId、type、documentId、index、step、actor。 */
    private void createTasks(String instanceId, String type, String documentId, int index, ApprovalStep step, Actor actor) {
        List<ApprovalStep.Role> stepRoles = new ArrayList<>();
        if ("SIGN".equalsIgnoreCase(step.getNodeType())) {
            stepRoles.addAll(step.getRoles());
        } else {
            stepRoles.add(new ApprovalStep.Role(step.getSelectedRoleKey(), step.getSelectedRoleName(), step.getNodeType(), 0));
        }
        for (ApprovalStep.Role role : stepRoles) {
            String roleKey = role.getRoleKey() == null || role.getRoleKey().isBlank() ? role.getRoleName() : role.getRoleKey();
            String roleName = role.getRoleName() == null || role.getRoleName().isBlank() ? roleKey : role.getRoleName();
            if (roleKey == null || roleKey.isBlank())
                throw ApiException.conflict("审批节点没有设置处理角色：" + step.getNodeName());
            Assignee assignee = assignee(roleKey, roleName, actor);
            queries.createTask(UUID.randomUUID().toString(), actor.organizationId(), instanceId, type, documentId, index,
                    step.getNodeKey(), step.getNodeName(), roleName, assignee.id(), assignee.name());
        }
    }

    /** 从角色独立表读取审批人：role_key 优先按角色 ID 匹配，名称仅作兼容展示。 */
    private Assignee assignee(String roleKey, String roleName, Actor actor) {
        if (developmentHeaders && isDevelopmentActor(actor.id())) {
            boolean finance = roleName.contains("财务") || roleName.contains("出纳") || roleName.contains("会计")
                    || roleKey.contains("finance") || roleKey.contains("cashier");
            return new Assignee(finance ? "demo.finance" : "demo.approver", finance ? "开发财务" : "开发审批人");
        }
        for (Role role : roles.list(actor)) {
            if (Boolean.FALSE.equals(role.getEnabled())) continue;
            if (!roleKey.equals(role.getId()) && !roleKey.equals(role.getName())
                    && !roleName.equals(role.getId()) && !roleName.equals(role.getName())) continue;
            if (role.getMembers() == null) continue;
            for (RoleMember member : role.getMembers()) {
                if (!activeMember(member)) continue;
                String id = member.getUserId();
                if (id == null || id.isBlank()) id = member.getMemberId();
                if (id != null && !id.isBlank()) {
                    String name = member.getName();
                    return new Assignee(id, name == null || name.isBlank() ? id : name);
                }
            }
        }
        if (developmentHeaders) {
            boolean finance = roleName.contains("财务") || roleName.contains("出纳") || roleName.contains("会计")
                    || roleKey.contains("finance") || roleKey.contains("cashier");
            return new Assignee(finance ? "demo.finance" : "demo.approver", finance ? "开发财务" : "开发审批人");
        }
        throw ApiException.conflict("审批角色“" + roleName + "”未分配人员");
    }

    /** 本地演示身份只在开发配置开启时覆盖真实角色成员，便于使用页面身份切换器完成整条审批流。 */
    private boolean isDevelopmentActor(String actorId) {
        return "demo.applicant".equals(actorId) || "demo.approver".equals(actorId) || "demo.finance".equals(actorId);
    }

    /** 离职或停用的成员不参与审批人选择。 */
    private boolean activeMember(RoleMember member) {
        String status = member.getStatus();
        if (status == null || status.isBlank()) return true;
        return !("0".equals(status) || "离职".equals(status) || "inactive".equalsIgnoreCase(status)
                || "disabled".equalsIgnoreCase(status));
    }

    /** 执行业务处理；关键参数：instanceId、stepIndex、step。 */
    private boolean stepComplete(String instanceId, int stepIndex, ApprovalStep step) {
        if ("SIGN".equalsIgnoreCase(step.getNodeType()) && "any".equalsIgnoreCase(step.getSignRule())) {
            queries.skipPendingAtStep(instanceId, stepIndex);
            return true;
        }
        Integer pending = queries.countPendingAtStep(instanceId, stepIndex);
        return pending == null || pending == 0;
    }

    /** 按步骤序号查找实例步骤。 */
    private ApprovalStep findStep(List<ApprovalStep> steps, int stepIndex) {
        for (ApprovalStep step : steps) if (step.getStepIndex() == stepIndex) return step;
        return null;
    }

    /** 查询数据；关键参数：steps、nodeName。 */
    private int findStep(List<ApprovalStep> steps, String nodeName) {
        for (int i = 0; i < steps.size(); i++) {
            ApprovalStep step = steps.get(i);
            if (nodeName.equals(step.getNodeName()) || nodeName.equals(step.getNodeKey())) return i;
        }
        return -1;
    }

    /** 执行业务处理；关键参数：task、type、id、actor、code、label、opinion。 */
    private void insertLog(TaskState task, String type, String id, Actor actor, String code, String label, String opinion) {
        queries.insertLog(actor.organizationId(), task.instanceId(), type, id, task.taskId(), task.stepIndex(), task.nodeName(), actor.id(), actor.name(), code, label, opinion);
    }

    /** 执行业务处理；关键参数：String、map、camel、snake。 */
    private Object value(Map<String, Object> map, String camel, String snake) {
        Object found = map.get(camel);
        return found != null || map.containsKey(camel) ? found : map.get(snake);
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

    /** 执行业务处理；关键参数：id、name。 */
    private record Assignee(String id, String name) { }
    private record TaskState(String taskId, String instanceId, int stepIndex, String nodeName, String assignedUserId,
                             String assignedRole, String status) { }
}
