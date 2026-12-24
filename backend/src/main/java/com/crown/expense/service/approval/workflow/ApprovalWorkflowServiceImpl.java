/**
 * 审批请求流程编排和状态流转。
 */
package com.crown.expense.service.approval.workflow;


import com.crown.expense.common.Java8Compat;
import com.crown.expense.service.approval.ApprovalRoleResolver;
import com.crown.expense.service.approval.ApprovalRoleResolver.ScopeContext;
import com.crown.expense.service.approval.ApprovalService;
import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.pojo.approval.ApprovalStep;
import com.crown.expense.pojo.resource.Department;
import com.crown.expense.pojo.resource.Role;
import com.crown.expense.service.config.ConfigService;
import com.crown.expense.service.document.DocumentService;
import com.crown.expense.service.finance.FinanceService;
import com.crown.expense.service.lease.LeaseService;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Coordinates approval workflow transactions across the approval, document, and finance domains. */
@Service
public class ApprovalWorkflowServiceImpl implements ApprovalWorkflowService {
    private static final Logger log = LoggerFactory.getLogger(ApprovalWorkflowServiceImpl.class);
    private static final String CASHIER_PAYMENT_NODE = "__cashier_payment__";
    private static final String CASHIER_ROLE_ID = "role-cashier";
    private static final String CASHIER_ROLE_CODE = "CASHIER";
    private final ApprovalService queries;
    private final Jsons jsons;
    private final ConfigService configs;
    private final DocumentService documents;
    private final ApprovalRoleResolver roleResolver;
    private final FinanceService finance;
    private final LeaseService leases;

    public ApprovalWorkflowServiceImpl(ApprovalService queries, Jsons jsons, ConfigService configs,
                           DocumentService documents, ApprovalRoleResolver roleResolver, FinanceService finance,
                           LeaseService leases) {
        this.queries = queries;
        this.jsons = jsons;
        this.configs = configs;
        this.documents = documents;
        this.roleResolver = roleResolver;
        this.finance = finance;
        this.leases = leases;
    }

    /** 查询数据；关键参数：tab、actor。 */
    public com.crown.expense.common.PageResult<JsonNode> page(String tab, int pageNum, int pageSize, String documentNo,
            String businessType, String summary, String applicant, String status, Actor actor) {
        return queries.page(tab, pageNum, pageSize, documentNo, businessType, summary, applicant, status, actor);
    }
    @Transactional
    /** 执行业务处理；关键参数：type、documentId、actor。 */
    public void start(String type, String documentId, JsonNode document, Actor actor) {
        JsonNode flow = configs.flow(document.path("formId").asText(document.path("businessTypeId").asText(type)));
        List<ApprovalStep> steps = buildSteps(flow.path("nodes"), document);
        ensureDepartmentInManagementScope(type, documentId, actor);
        if (requiresCashierPayment(type, document)) {
            ApprovalStep last = steps.isEmpty() ? null : steps.get(steps.size() - 1);
            int index = last != null && "APPROVER".equals(last.getNodeType())
                    && isCashierRole(last.getSelectedRoleKey(), last.getSelectedRoleName())
                    ? last.getStepIndex() : steps.size();
            ApprovalStep payment = cashierPaymentStep(index);
            resolveStepRoles(type, documentId, payment, actor);
            if (index == steps.size()) steps.add(payment);
            else steps.set(index, payment);
        }
        if (steps.isEmpty()) throw ApiException.conflict("审批流程没有可执行的审批节点");
        // 提交前先校验下一环节（首节点）在单据所属部门/门店下是否有人可审批，避免产生半截实例。
        resolveStepRoles(type, documentId, steps.get(0), actor);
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
    @Transactional(isolation = Isolation.READ_COMMITTED)
    /** 执行业务处理；关键参数：type、id、body、actor。 */
    public JsonNode act(String type, String id, JsonNode body, Actor actor) {
        documents.table(type);
        String taskId = body.path("taskId").asText("");
        String action = body.path("actionCode").asText("").toUpperCase();
        if (!Java8Compat.listOf("APPROVE", "RETURN").contains(action)) throw ApiException.badRequest("不支持的审批操作");
        Map<String, Object> state = queries.findTask(taskId, type, id, actor.organizationId());
        if (state == null) throw ApiException.notFound("审批任务不存在");
        String instanceId = string(state, "instanceId", "instance_id");
        // 锁定审批实例，串行化同一单据的并发审批：多人同时处理时只有第一个事务生效，其余在锁释放后看到最新状态。
        String locked = queries.lockInstance(instanceId);
        if (locked == null) throw ApiException.conflict("审批实例不存在或已失效");
        // 拿到锁后重新读取任务，READ_COMMITTED 下可看到前序事务已提交的最新状态。
        state = queries.findTask(taskId, type, id, actor.organizationId());
        if (state == null) throw ApiException.notFound("审批任务不存在");
        TaskState task = toTaskState(state);
        if (!"PENDING".equals(task.status())) throw ApiException.conflict("该审批任务已处理");
        if (!"ACTIVE".equals(task.instanceStatus())) throw ApiException.conflict("该审批流程已结束或已变更");
        if (task.currentStep() != task.stepIndex()) throw ApiException.conflict("审批流程已流转，该审批任务已失效");
        String documentDepartmentId = roleResolver.documentDepartmentId(actor.organizationId(), type, id);
        if (!canHandle(task, actor, documentDepartmentId)) throw new ApiException(HttpStatus.FORBIDDEN, "当前用户无权处理此审批任务");
        log.info("审批操作 action={} taskId={} nodeName={} type={} documentId={} actor={}", action, taskId, task.nodeName(), type, id, actor.id());
        String opinion = body.path("opinion").asText("").trim();
        if ("RETURN".equals(action) && Java8Compat.isBlank(opinion)) throw ApiException.badRequest("退回必须填写审批意见");
        List<ApprovalStep> steps = queries.steps(task.instanceId());
        if (steps.isEmpty()) throw ApiException.conflict("审批流程步骤快照不存在");
        ApprovalStep currentStep = findStep(steps, task.stepIndex());
        if (currentStep == null) throw ApiException.conflict("审批流程步骤不存在");
        // 通过前先校验下一个环节是否有人可审批；无人可审批时阻断本次操作并提示配置角色。
        int nextIndex = task.stepIndex() + 1;
        boolean approvesStep = "APPROVE".equals(action) && lastPendingAtStep(task.instanceId(), task.stepIndex(), currentStep);
        boolean cashierPayment = CASHIER_PAYMENT_NODE.equals(currentStep.getNodeKey());
        if ("APPROVE".equals(action) && cashierPayment && roleResolver.roles(actor).stream().noneMatch(role ->
                Objects.equals(role.getId(), task.assignedRole()) && isCashierRole(role.getId(), role.getCode()))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "只有出纳可以确认付款");
        }
        ApprovalStep nextStep = nextIndex < steps.size() ? steps.get(nextIndex) : null;
        if (approvesStep && nextStep == null && !cashierPayment
                && requiresCashierPayment(type, documents.findRaw(type, id))) {
            // 已在途的旧实例没有出纳步骤，在最后一个业务审批完成时补入。
            nextStep = cashierPaymentStep(nextIndex);
            queries.replaceSteps(task.instanceId(), Java8Compat.listOf(nextStep));
        }
        if (approvesStep && nextStep != null) {
            resolveStepRoles(type, id, nextStep, actor);
        }
        String actionLabel = "APPROVE".equals(action) ? "通过" : "退回";
        int updated = queries.updateTaskStatus("APPROVE".equals(action) ? "APPROVED" : "RETURNED", taskId);
        if (updated != 1) throw ApiException.conflict("该审批任务已处理");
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
        if (nextStep == null) {
            documents.updateApprovalStatus(type, id, actor.organizationId(), type.equals("PREAPPROVAL") ? "EFFECTIVE" : "APPROVED");
            queries.setInstanceStatus("COMPLETED", task.instanceId());
            if (documents.latestPendingChange(type, id) != null) documents.resolvePendingChange(type, id, true);
            if ("PREAPPROVAL".equals(type)) {
                JsonNode approved = documents.findRaw(type, id);
                leases.syncApprovedPreapproval(approved, actor);
                return approved;
            }
            if (!"PREAPPROVAL".equals(type)) {
                String paymentMethodId = cashierPayment ? body.path("paymentMethodId").asText("") : "";
                finance.generateForApprovedDocument(type, id, paymentMethodId, actor);
            }
        } else {
            queries.setInstanceStep(nextIndex, task.instanceId());
            createTasks(task.instanceId(), type, id, nextIndex, nextStep, actor);
        }
        return documents.findRaw(type, id);
    }

    private boolean requiresCashierPayment(String type, JsonNode document) {
        String formId = document.path("formId").asText(document.path("businessTypeId").asText(type));
        JsonNode options = configs.documentOptions(formId, false);
        return options != null && options.path("needDetail").asBoolean(false);
    }

    private boolean isCashierRole(String key, String code) {
        return CASHIER_ROLE_ID.equals(key) || CASHIER_ROLE_CODE.equals(key) || CASHIER_ROLE_CODE.equals(code);
    }

    private ApprovalStep cashierPaymentStep(int index) {
        ApprovalStep step = new ApprovalStep();
        step.setStepId(UUID.randomUUID().toString());
        step.setStepIndex(index);
        step.setNodeKey(CASHIER_PAYMENT_NODE);
        step.setNodeName("出纳付款");
        step.setNodeType("APPROVER");
        step.setSelectedRoleKey(CASHIER_ROLE_ID);
        step.setSelectedRoleName("出纳");
        step.getRoles().add(new ApprovalStep.Role(CASHIER_ROLE_ID, "出纳", "APPROVER", 0));
        return step;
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
            String nodeKey = node.path("id").asText(step.getStepId());
            step.setNodeKey(CASHIER_PAYMENT_NODE.equals(nodeKey) ? step.getStepId() : nodeKey);
            step.setNodeName(node.path("name").asText("审批节点"));
            if ("approver".equals(type)) {
                step.setNodeType("APPROVER");
                String roleName = node.path("role").asText("");
                String roleKey = node.path("roleKey").asText(roleName);
                if (Java8Compat.isBlank(roleName)) roleName = roleKey;
                if (Java8Compat.isBlank(roleKey)) throw ApiException.conflict("审批节点未配置角色：" + step.getNodeName());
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
                        if (Java8Compat.isBlank(roleName)) continue;
                        String roleKey = i < signRoleKeys.size() ? signRoleKeys.get(i).asText(roleName) : roleName;
                        if (Java8Compat.isBlank(roleKey)) roleKey = roleName;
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
                if (Java8Compat.isBlank(roleName)) roleName = roleKey;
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
        switch (field) {
            case "金额": return document.path("totalAmount").asText("0");
            case "所属部门": return document.path("department").asText("");
            case "账套": return document.path("accountSetCode").asText("");
            case "费用类型": return form.path("feeType").asText(form.path("businessTypeName").asText(""));
            default: return form.path(field).asText("");
        }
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

    /** 创建或保存数据；每个角色生成一条不绑定具体人员的任务，由角色成员动态认领。 */
    private void createTasks(String instanceId, String type, String documentId, int index, ApprovalStep step, Actor actor) {
        List<Role> resolvedRoles = resolveStepRoles(type, documentId, step, actor);
        for (Role configured : resolvedRoles) {
            // assigned_role 保存角色标识（岗位），assigned_user_id / assigned_user_name 留空，处理人按角色成员及其管理范围动态查询。
            queries.createTask(UUID.randomUUID().toString(), actor.organizationId(), instanceId, type, documentId, index,
                    step.getNodeKey(), step.getNodeName(), configured.getId(), null, null);
        }
    }

    /**
     * 校验审批步骤配置的角色在单据所属部门/门店范围内有在职可审批人员，并返回可用的角色配置。
     * 审批人/会签（全部）节点要求每个角色都有可审批人员；会签（任一）节点至少一个角色有可审批人员即可。
     */
    private List<Role> resolveStepRoles(String type, String documentId, ApprovalStep step, Actor actor) {
        List<ApprovalStep.Role> stepRoles = new ArrayList<>();
        if ("SIGN".equalsIgnoreCase(step.getNodeType())) {
            stepRoles.addAll(step.getRoles());
        } else {
            stepRoles.add(new ApprovalStep.Role(step.getSelectedRoleKey(), step.getSelectedRoleName(), step.getNodeType(), 0));
        }
        ScopeContext context = roleResolver.context(actor);
        List<Role> roleRows = context.getRoles();
        String documentDepartmentId = roleResolver.documentDepartmentId(actor.organizationId(), type, documentId);
        String departmentName = departmentName(context, documentDepartmentId);
        String departmentText = departmentName == null ? "当前部门/门店" : "部门/门店【" + departmentName + "】";
        boolean anySign = "SIGN".equalsIgnoreCase(step.getNodeType()) && "any".equalsIgnoreCase(step.getSignRule());
        List<Role> resolved = new ArrayList<>();
        List<String> unavailableRoleNames = new ArrayList<>();
        for (ApprovalStep.Role role : stepRoles) {
            String roleKey = role.getRoleKey() == null || Java8Compat.isBlank(role.getRoleKey()) ? role.getRoleName() : role.getRoleKey();
            String roleName = role.getRoleName() == null || Java8Compat.isBlank(role.getRoleName()) ? roleKey : role.getRoleName();
            if (roleKey == null || Java8Compat.isBlank(roleKey))
                throw ApiException.conflict("审批节点没有设置处理角色：" + step.getNodeName());
            Role configured = CASHIER_PAYMENT_NODE.equals(step.getNodeKey())
                    ? roleRows.stream().filter(candidate -> !Boolean.FALSE.equals(candidate.getEnabled())
                            && isCashierRole(candidate.getId(), candidate.getCode())).findFirst().orElse(null)
                    : roleResolver.primaryRole(roleRows, roleKey);
            if (configured == null) {
                if (anySign) { unavailableRoleNames.add(roleName); continue; }
                throw ApiException.conflict("下一环节“" + step.getNodeName() + "”配置的角色“" + roleName
                        + "”不存在或已停用，请先在角色管理中配置" + departmentText + "对应的“" + roleName + "”角色");
            }
            String displayName = configured.getName() == null || Java8Compat.isBlank(configured.getName()) ? roleName : configured.getName();
            boolean hasCandidate = roleResolver.hasScopedCandidate(context, documentDepartmentId, configured.getId());
            if (!hasCandidate) {
                if (anySign) { unavailableRoleNames.add(displayName); continue; }
                throw ApiException.conflict("下一环节“" + step.getNodeName() + "”没有可审批人员，请先在角色管理中配置"
                        + departmentText + "对应的“" + displayName + "”角色人员");
            }
            if (resolved.stream().noneMatch(candidate -> Objects.equals(candidate.getId(), configured.getId()))) {
                resolved.add(configured);
            }
        }
        if (resolved.isEmpty()) {
            String roleNames = String.join("、", unavailableRoleNames);
            throw ApiException.conflict("下一环节“" + step.getNodeName() + "”没有可审批人员，请先在角色管理中配置"
                    + departmentText + "对应的“" + roleNames + "”角色人员");
        }
        return resolved;
    }

    /** 校验单据所属部门/门店在当前提交人的管理范围内（管理范围为全部组织或无角色成员时不限制）。 */
    private void ensureDepartmentInManagementScope(String type, String documentId, Actor actor) {
        ScopeContext context = roleResolver.context(actor);
        boolean[] all = new boolean[]{false};
        List<String> managedOrgIds = roleResolver.manageableOrgIds(context, actor, all);
        if (all[0]) return;
        String documentDepartmentId = roleResolver.documentDepartmentId(actor.organizationId(), type, documentId);
        if (documentDepartmentId != null && managedOrgIds.contains(documentDepartmentId.trim())) return;
        throw ApiException.badRequest("所属部门/门店不在当前人员的管理范围内，请重新选择");
    }

    /** 单据所属部门/门店名称；无法匹配时返回 null。 */
    private String departmentName(ScopeContext context, String documentDepartmentId) {
        if (context == null || documentDepartmentId == null || Java8Compat.isBlank(documentDepartmentId)) return null;
        Department department = context.getDepartmentById().get(documentDepartmentId.trim());
        if (department == null || department.getName() == null || Java8Compat.isBlank(department.getName())) return null;
        return department.getName().trim();
    }

    /** 本次通过后当前步骤是否完成：会签或签直接完成；其余在无其他待处理任务时完成。 */
    private boolean lastPendingAtStep(String instanceId, int stepIndex, ApprovalStep step) {
        if ("SIGN".equalsIgnoreCase(step.getNodeType()) && "any".equalsIgnoreCase(step.getSignRule())) return true;
        Integer pending = queries.countPendingAtStep(instanceId, stepIndex);
        return pending == null || pending <= 1;
    }

    /** 审批任务转状态快照，包含实例状态与当前步骤用于防重入校验。 */
    private TaskState toTaskState(Map<String, Object> state) {
        Number stepIndex = number(state, "stepIndex", "step_index");
        Number currentStep = number(state, "currentStep", "current_step");
        return new TaskState(
                string(state, "taskId", "task_id"), string(state, "instanceId", "instance_id"),
                stepIndex == null ? -1 : stepIndex.intValue(), string(state, "nodeName", "node_name"),
                string(state, "assignedUserId", "assigned_user_id"), string(state, "assignedRole", "assigned_role"),
                string(state, "taskStatus", "task_status"), string(state, "instanceStatus", "instance_status"),
                currentStep == null ? -1 : currentStep.intValue());
    }

    /** 角色池任务：当前操作者必须是任务角色下的在职成员，且其管理范围覆盖单据所属部门/门店；无角色的历史直派任务仍按处理人校验。 */
    private boolean canHandle(TaskState task, Actor actor, String documentDepartmentId) {
        if (actor == null || actor.id() == null || Java8Compat.isBlank(actor.id())) return false;
        String assignedRole = task.assignedRole();
        if (assignedRole != null && !Java8Compat.isBlank(assignedRole)) {
            return roleResolver.hasScopedMember(roleResolver.context(actor), actor, documentDepartmentId, assignedRole);
        }
        return task.assignedUserId() != null
                && roleResolver.actorIds(roleResolver.context(actor), actor).contains(task.assignedUserId());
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
        return found instanceof Number ? (Number) found : null;
    }

    /** 审批任务运行态快照。 */
    private static final class TaskState {
        private final String taskId;
        private final String instanceId;
        private final int stepIndex;
        private final String nodeName;
        private final String assignedUserId;
        private final String assignedRole;
        private final String status;
        private final String instanceStatus;
        private final int currentStep;

        private TaskState(String taskId, String instanceId, int stepIndex, String nodeName, String assignedUserId,
                          String assignedRole, String status, String instanceStatus, int currentStep) {
            this.taskId = taskId;
            this.instanceId = instanceId;
            this.stepIndex = stepIndex;
            this.nodeName = nodeName;
            this.assignedUserId = assignedUserId;
            this.assignedRole = assignedRole;
            this.status = status;
            this.instanceStatus = instanceStatus;
            this.currentStep = currentStep;
        }

        private String taskId() { return taskId; }

        private String instanceId() { return instanceId; }

        private int stepIndex() { return stepIndex; }

        private String nodeName() { return nodeName; }

        private String assignedUserId() { return assignedUserId; }

        private String assignedRole() { return assignedRole; }

        private String status() { return status; }

        private String instanceStatus() { return instanceStatus; }

        private int currentStep() { return currentStep; }
    }
}
