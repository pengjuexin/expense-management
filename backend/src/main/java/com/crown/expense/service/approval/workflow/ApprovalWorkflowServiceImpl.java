/**
 * 审批请求流程编排和状态流转。
 */
package com.crown.expense.service.approval.workflow;

import com.crown.expense.service.approval.ApprovalService;
import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.service.config.ConfigService;
import com.crown.expense.service.resource.ResourceService;
import com.crown.expense.service.document.DocumentService;
import com.crown.expense.service.finance.FinanceService;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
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
    private final ResourceService resources;
    private final FinanceService finance;
    private final boolean developmentHeaders;

    public ApprovalWorkflowServiceImpl(ApprovalService queries, Jsons jsons, ConfigService configs,
                           DocumentService documents, ResourceService resources, FinanceService finance,
                           @Value("${app.auth.allow-development-headers:false}") boolean developmentHeaders) {
        this.queries = queries;
        this.jsons = jsons;
        this.configs = configs;
        this.documents = documents;
        this.resources = resources;
        this.finance = finance;
        this.developmentHeaders = developmentHeaders;
    }

    /** 查询数据；关键参数：tab、actor。 */
    public List<JsonNode> list(String tab, Actor actor) { return queries.list(tab, actor); }
    public com.crown.expense.common.PageResult<JsonNode> page(String tab, int pageNum, int pageSize, String documentNo,
            String businessType, String summary, String applicant, String status, Actor actor) {
        return queries.page(tab, pageNum, pageSize, documentNo, businessType, summary, applicant, status, actor);
    }
    /** 执行业务处理；关键参数：type、id、actor。 */
    public List<JsonNode> history(String type, String id, Actor actor) { return queries.history(type, id, actor); }
    @Transactional
    /** 执行业务处理；关键参数：type、documentId、actor。 */
    public void start(String type, String documentId, Actor actor) {
        JsonNode document = documents.findRaw(type, documentId);
        JsonNode flow = configs.flow(document.path("formId").asText(document.path("businessTypeId").asText(type)));
        ArrayNode steps = buildSteps(flow.path("nodes"), document);
        if (steps.isEmpty()) throw ApiException.conflict("审批流程没有可执行的审批节点");
        String instanceId = UUID.randomUUID().toString();
        ObjectNode snapshot = jsons.mapper().createObjectNode(); snapshot.set("flow", flow); snapshot.set("steps", steps);
        queries.createInstance(instanceId, actor.organizationId(), type, documentId,
                flow.path("id").asText(document.path("formId").asText(type)), jsons.number(flow, "flowVersionId", 1), jsons.write(snapshot));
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
                string(state, "taskStatus", "task_status"), jsons.parse(string(state, "flowSnapshot", "flow_snapshot")),
                number(state, "currentStep", "current_step").intValue()));
        if (states.isEmpty()) throw ApiException.notFound("审批任务不存在");
        TaskState task = states.get(0);
        if (!"PENDING".equals(task.status())) throw ApiException.conflict("该审批任务已处理");
        if (task.assignedUserId() != null && !actor.id().equals(task.assignedUserId())) throw new ApiException(HttpStatus.FORBIDDEN, "当前用户无权处理此审批任务");
        log.info("审批操作 action={} taskId={} nodeName={} type={} documentId={} actor={}", action, taskId, task.nodeName(), type, id, actor.id());
        String opinion = body.path("opinion").asText("").trim();
        if ("RETURN".equals(action) && opinion.isBlank()) throw ApiException.badRequest("退回必须填写审批意见");
        JsonNode steps = task.snapshot().path("steps");
        JsonNode currentStep = steps.path(task.stepIndex());
        String actionLabel = "APPROVE".equals(action) ? "通过" : "退回";
        queries.updateTaskStatus("APPROVE".equals(action) ? "APPROVED" : "RETURNED", taskId);
        insertLog(task, type, id, actor, action, actionLabel, opinion);

        if ("RETURN".equals(action)) {
            String returnTo = body.path("returnTo").asText("start");
            if ("node".equals(returnTo)) {
                String returnNode = body.path("returnNode").asText("");
                int target = findStep(steps, returnNode);
                if (target < 0) throw ApiException.badRequest("退回节点不存在");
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
        } else {
            queries.setInstanceStep(nextIndex, task.instanceId());
            createTasks(task.instanceId(), type, id, nextIndex, steps.get(nextIndex), actor);
        }
        return documents.findRaw(type, id);
    }
    /** 执行业务处理；关键参数：nodes、document。 */
    private ArrayNode buildSteps(JsonNode nodes, JsonNode document) {
        ArrayNode result = jsons.mapper().createArrayNode();
        for (JsonNode node : nodes) {
            String type = node.path("type").asText();
            if ("start".equals(type) || "end".equals(type)) continue;
            ObjectNode step = jsons.mapper().createObjectNode();
            step.put("id", node.path("id").asText(UUID.randomUUID().toString()));
            step.put("name", node.path("name").asText("审批节点")); step.put("type", type);
            if ("approver".equals(type)) step.put("role", node.path("role").asText(""));
            else if ("sign".equals(type)) { step.set("roles", node.path("roles").deepCopy()); step.put("rule", node.path("rule").asText("all")); }
            else if ("condition".equals(type)) {
                boolean matched = evaluate(node, document);
                step.put("matched", matched); step.put("role", node.path(matched ? "yesRole" : "noRole").asText(""));
                step.put("name", node.path("name").asText("条件审批"));
            } else continue;
            if ("approver".equals(type) && step.path("role").asText().isBlank()) throw ApiException.conflict("审批节点未配置角色：" + step.path("name").asText());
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
            JsonNode form = document.path("formData");
            String actual = switch (field) {
                case "金额" -> document.path("totalAmount").asText("0");
                case "所属部门" -> document.path("department").asText("");
                case "账套" -> document.path("accountSetCode").asText("");
                case "费用类型" -> form.path("feeType").asText(form.path("businessTypeName").asText(""));
                default -> form.path(field).asText("");
            };
            boolean one = compare(actual, expected, operator);
            result = or ? result || one : result && one;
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
    private void createTasks(String instanceId, String type, String documentId, int index, JsonNode step, Actor actor) {
        List<String> roles = new ArrayList<>();
        if ("sign".equals(step.path("type").asText()) && step.path("roles").isArray()) step.path("roles").forEach(role -> roles.add(role.asText()));
        else roles.add(step.path("role").asText(""));
        if (roles.stream().anyMatch(String::isBlank)) throw ApiException.conflict("审批节点没有设置处理角色：" + step.path("name").asText());
        for (String role : roles) {
            Assignee assignee = assignee(role, actor);
            queries.createTask(UUID.randomUUID().toString(), actor.organizationId(), instanceId, type, documentId, index,
                    step.path("id").asText(), step.path("name").asText(), role, assignee.id(), assignee.name());
        }
    }

    /** 执行业务处理；关键参数：roleName、actor。 */
    private Assignee assignee(String roleName, Actor actor) {
        for (JsonNode role : resources.list("role", actor)) {
            if (!roleName.equals(role.path("name").asText()) && !roleName.equals(role.path("id").asText())) continue;
            for (JsonNode member : resources.listByParent("role-member", role.path("id").asText(), actor)) {
                String id = member.path("userId").asText(member.path("memberId").asText());
                if (!id.isBlank()) return new Assignee(id, member.path("name").asText(member.path("userName").asText(id)));
            }
        }
        if (developmentHeaders) {
            boolean finance = roleName.contains("财务") || roleName.contains("出纳") || roleName.contains("会计");
            return new Assignee(finance ? "demo.finance" : "demo.approver", finance ? "开发财务" : "开发审批人");
        }
        throw ApiException.conflict("审批角色“" + roleName + "”未分配人员");
    }

    /** 执行业务处理；关键参数：instanceId、stepIndex、step。 */
    private boolean stepComplete(String instanceId, int stepIndex, JsonNode step) {
        if ("sign".equals(step.path("type").asText()) && "any".equalsIgnoreCase(step.path("rule").asText("all"))) {
            queries.skipPendingAtStep(instanceId, stepIndex);
            return true;
        }
        Integer pending = queries.countPendingAtStep(instanceId, stepIndex);
        return pending == null || pending == 0;
    }

    /** 查询数据；关键参数：steps、nodeName。 */
    private int findStep(JsonNode steps, String nodeName) {
        for (int i = 0; i < steps.size(); i++) if (nodeName.equals(steps.get(i).path("name").asText()) || nodeName.equals(steps.get(i).path("id").asText())) return i;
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
                             String assignedRole, String status, JsonNode snapshot, int currentStep) { }
}
