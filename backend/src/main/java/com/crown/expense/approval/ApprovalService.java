package com.crown.expense.approval;

import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.config.ConfigService;
import com.crown.expense.data.ResourceStore;
import com.crown.expense.document.DocumentService;
import com.crown.expense.finance.FinanceService;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class ApprovalService {
    private final JdbcTemplate jdbc;
    private final Jsons jsons;
    private final ConfigService configs;
    private final DocumentService documents;
    private final ResourceStore resources;
    private final FinanceService finance;
    private final boolean developmentHeaders;

    public ApprovalService(JdbcTemplate jdbc, Jsons jsons, ConfigService configs, DocumentService documents,
                           ResourceStore resources, FinanceService finance,
                           @Value("${app.auth.allow-development-headers:false}") boolean developmentHeaders) {
        this.jdbc = jdbc;
        this.jsons = jsons;
        this.configs = configs;
        this.documents = documents;
        this.resources = resources;
        this.finance = finance;
        this.developmentHeaders = developmentHeaders;
    }

    @Transactional
    public void start(String type, String documentId, Actor actor) {
        JsonNode document = documents.findRaw(type, documentId);
        JsonNode flow = configs.flow(document.path("formId").asText(document.path("businessTypeId").asText(type)));
        ArrayNode steps = buildSteps(flow.path("nodes"), document);
        if (steps.isEmpty()) throw ApiException.conflict("审批流程没有可执行的审批节点");
        String instanceId = UUID.randomUUID().toString();
        ObjectNode snapshot = jsons.mapper().createObjectNode(); snapshot.set("flow", flow); snapshot.set("steps", steps);
        jdbc.update("INSERT INTO feikong_approval_instance(instance_id,organization_id,document_type,document_id,flow_key,flow_version_id,flow_snapshot,current_step,status) " +
                        "VALUES(?,?,?,?,?,?,CAST(? AS JSON),0,'ACTIVE') ON DUPLICATE KEY UPDATE instance_id=VALUES(instance_id),organization_id=VALUES(organization_id),flow_key=VALUES(flow_key),flow_version_id=VALUES(flow_version_id),flow_snapshot=VALUES(flow_snapshot),current_step=0,status='ACTIVE',created_at=CURRENT_TIMESTAMP(3),completed_at=NULL",
                instanceId, actor.organizationId(), type, documentId, flow.path("id").asText(document.path("formId").asText(type)),
                jsons.number(flow, "flowVersionId", 1), jsons.write(snapshot));
        jdbc.update("UPDATE feikong_approval_task SET task_status='CANCELLED',handled_at=CURRENT_TIMESTAMP(3) WHERE organization_id=? AND document_type=? AND document_id=? AND task_status='PENDING'", actor.organizationId(), type, documentId);
        Integer previousSubmissions = jdbc.queryForObject("SELECT COUNT(*) FROM feikong_approval_log WHERE organization_id=? AND document_type=? AND document_id=? AND action_code IN ('SUBMIT','RESUBMIT')",
                Integer.class, actor.organizationId(), type, documentId);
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
        jdbc.update("INSERT INTO feikong_approval_log(organization_id,instance_id,document_type,document_id,task_id,step_index,node_name,actor_id,actor_name,action_code,action_label,opinion) VALUES(?,?,?,?,NULL,-1,?,?,?,?,?,?)",
                actor.organizationId(), instanceId, type, documentId, startNodeName, actor.id(), actor.name(), submitCode, submitLabel, "");
        createTasks(instanceId, type, documentId, 0, steps.get(0), actor);
    }

    public List<JsonNode> list(String tab, Actor actor) {
        return switch (tab) {
            case "todo" -> jdbc.query("SELECT t.task_id,t.node_name AS current_node,t.assigned_role,t.assigned_user_name,t.arrived_at,i.flow_snapshot,d.* FROM feikong_approval_task t " +
                            "JOIN feikong_approval_instance i ON i.instance_id=t.instance_id AND i.organization_id=t.organization_id " +
                            "JOIN v_doc_index d ON d.organization_id=t.organization_id AND d.document_type=t.document_type AND d.document_id=t.document_id " +
                            "WHERE t.task_status='PENDING' AND t.assigned_user_id=? AND t.organization_id=? ORDER BY t.arrived_at",
                    (rs, index) -> taskRow(rs), actor.id(), actor.organizationId());
            case "done" -> jdbc.query("SELECT l.task_id,l.node_name AS current_node,l.action_label,l.created_at AS handled_at,t.arrived_at,t.assigned_user_name,i.flow_snapshot,d.* FROM feikong_approval_log l LEFT JOIN feikong_approval_task t ON t.task_id=l.task_id AND t.organization_id=l.organization_id LEFT JOIN feikong_approval_instance i ON i.organization_id=l.organization_id AND i.document_type=l.document_type AND i.document_id=l.document_id JOIN v_doc_index d ON d.organization_id=l.organization_id AND d.document_type=l.document_type AND d.document_id=l.document_id WHERE l.actor_id=? AND l.organization_id=? AND l.action_code IN ('APPROVE','RETURN') ORDER BY l.created_at DESC",
                    (rs, index) -> taskRow(rs), actor.id(), actor.organizationId());
            case "history" -> approvalHistory(actor);
            default -> throw ApiException.badRequest("未知审批列表类型");
        };
    }

    private List<JsonNode> approvalHistory(Actor actor) {
        String sql = "SELECT l.task_id,l.node_name AS current_node,l.action_label,l.created_at AS handled_at,t.arrived_at,t.assigned_user_name,i.flow_snapshot,d.* " +
                "FROM feikong_approval_log l " +
                "LEFT JOIN feikong_approval_task t ON t.task_id=l.task_id AND t.organization_id=l.organization_id " +
                "LEFT JOIN feikong_approval_instance i ON i.organization_id=l.organization_id AND i.document_type=l.document_type AND i.document_id=l.document_id " +
                "JOIN v_doc_index d ON d.organization_id=l.organization_id AND d.document_type=l.document_type AND d.document_id=l.document_id " +
                "WHERE l.actor_id=? AND l.organization_id=? AND l.action_code IN ('APPROVE','RETURN') " +
                "UNION ALL " +
                "SELECT t.task_id,t.node_name AS current_node,'由其他会签人通过' AS action_label,t.handled_at AS handled_at,t.arrived_at,t.assigned_user_name,i.flow_snapshot,d.* " +
                "FROM feikong_approval_task t " +
                "JOIN feikong_approval_instance i ON i.instance_id=t.instance_id AND i.organization_id=t.organization_id " +
                "JOIN v_doc_index d ON d.organization_id=t.organization_id AND d.document_type=t.document_type AND d.document_id=t.document_id " +
                "WHERE t.task_status='SKIPPED' AND t.assigned_user_id=? AND t.organization_id=? " +
                "AND LOWER(JSON_UNQUOTE(JSON_EXTRACT(i.flow_snapshot,CONCAT('$.steps[',t.step_index,'].type'))))='sign' " +
                "AND LOWER(JSON_UNQUOTE(JSON_EXTRACT(i.flow_snapshot,CONCAT('$.steps[',t.step_index,'].rule'))))='any' " +
                "AND EXISTS (SELECT 1 FROM feikong_approval_task winner WHERE winner.instance_id=t.instance_id AND winner.step_index=t.step_index " +
                "AND winner.task_status='APPROVED' AND winner.assigned_user_id<>t.assigned_user_id) " +
                "ORDER BY handled_at DESC, task_id";
        return jdbc.query(sql, (rs, index) -> taskRow(rs), actor.id(), actor.organizationId(), actor.id(), actor.organizationId());
    }

    public List<JsonNode> todos(Actor actor) { return list("todo", actor); }

    @Transactional
    public JsonNode act(String type, String id, JsonNode body, Actor actor) {
        documents.table(type);
        String taskId = body.path("taskId").asText("");
        String action = body.path("actionCode").asText("").toUpperCase();
        if (!List.of("APPROVE", "RETURN").contains(action)) throw ApiException.badRequest("不支持的审批操作");
        List<TaskState> states = jdbc.query("SELECT t.task_id,t.instance_id,t.step_index,t.node_name,t.assigned_user_id,t.assigned_role,t.task_status,i.flow_snapshot,i.current_step " +
                        "FROM feikong_approval_task t JOIN feikong_approval_instance i ON i.instance_id=t.instance_id " +
                        "WHERE t.task_id=? AND t.document_type=? AND t.document_id=? AND t.organization_id=?",
                (rs, index) -> new TaskState(rs.getString("task_id"), rs.getString("instance_id"), rs.getInt("step_index"), rs.getString("node_name"), rs.getString("assigned_user_id"), rs.getString("assigned_role"), rs.getString("task_status"), jsons.parse(rs.getString("flow_snapshot")), rs.getInt("current_step")),
                taskId, type, id, actor.organizationId());
        if (states.isEmpty()) throw ApiException.notFound("审批任务不存在");
        TaskState task = states.get(0);
        if (!"PENDING".equals(task.status())) throw ApiException.conflict("该审批任务已处理");
        if (task.assignedUserId() != null && !actor.id().equals(task.assignedUserId())) throw new ApiException(HttpStatus.FORBIDDEN, "当前用户无权处理此审批任务");
        String opinion = body.path("opinion").asText("").trim();
        if ("RETURN".equals(action) && opinion.isBlank()) throw ApiException.badRequest("退回必须填写审批意见");
        JsonNode steps = task.snapshot().path("steps");
        JsonNode currentStep = steps.path(task.stepIndex());
        String actionLabel = "APPROVE".equals(action) ? "通过" : "退回";
        jdbc.update("UPDATE feikong_approval_task SET task_status=?,handled_at=CURRENT_TIMESTAMP(3) WHERE task_id=? AND task_status='PENDING'", "APPROVE".equals(action) ? "APPROVED" : "RETURNED", taskId);
        insertLog(task, type, id, actor, action, actionLabel, opinion);

        if ("RETURN".equals(action)) {
            String returnTo = body.path("returnTo").asText("start");
            if ("node".equals(returnTo)) {
                String returnNode = body.path("returnNode").asText("");
                int target = findStep(steps, returnNode);
                if (target < 0) throw ApiException.badRequest("退回节点不存在");
                jdbc.update("UPDATE feikong_approval_task SET task_status='CANCELLED',handled_at=CURRENT_TIMESTAMP(3) WHERE instance_id=? AND task_status='PENDING'", task.instanceId());
                jdbc.update("UPDATE feikong_approval_instance SET current_step=?,status='ACTIVE' WHERE instance_id=?", target, task.instanceId());
                createTasks(task.instanceId(), type, id, target, steps.get(target), actor);
                jdbc.update("UPDATE " + documents.table(type) + " SET status='PENDING_APPROVAL',updated_at=CURRENT_TIMESTAMP(3) WHERE organization_id=? AND document_id=?", actor.organizationId(), id);
            } else {
                jdbc.update("UPDATE feikong_approval_task SET task_status='CANCELLED',handled_at=CURRENT_TIMESTAMP(3) WHERE instance_id=? AND task_status='PENDING'", task.instanceId());
                finance.releaseInvoices(type, id, actor);
                jdbc.update("UPDATE " + documents.table(type) + " SET status=?,updated_at=CURRENT_TIMESTAMP(3) WHERE organization_id=? AND document_id=?", type.equals("PREAPPROVAL") && documents.latestPendingChange(type, id) != null ? "EFFECTIVE" : "RETURNED", actor.organizationId(), id);
                jdbc.update("UPDATE feikong_approval_instance SET status='RETURNED',completed_at=CURRENT_TIMESTAMP(3) WHERE instance_id=?", task.instanceId());
                if (documents.latestPendingChange(type, id) != null) documents.resolvePendingChange(type, id, false);
            }
            return documents.findRaw(type, id);
        }

        boolean stepComplete = stepComplete(task.instanceId(), task.stepIndex(), currentStep);
        if (!stepComplete) return documents.findRaw(type, id);
        int nextIndex = task.stepIndex() + 1;
        if (nextIndex >= steps.size()) {
            jdbc.update("UPDATE " + documents.table(type) + " SET status=?,updated_at=CURRENT_TIMESTAMP(3) WHERE organization_id=? AND document_id=?", type.equals("PREAPPROVAL") ? "EFFECTIVE" : "APPROVED", actor.organizationId(), id);
            jdbc.update("UPDATE feikong_approval_instance SET status='COMPLETED',completed_at=CURRENT_TIMESTAMP(3) WHERE instance_id=?", task.instanceId());
            if (documents.latestPendingChange(type, id) != null) documents.resolvePendingChange(type, id, true);
        } else {
            jdbc.update("UPDATE feikong_approval_instance SET current_step=? WHERE instance_id=?", nextIndex, task.instanceId());
            createTasks(task.instanceId(), type, id, nextIndex, steps.get(nextIndex), actor);
        }
        return documents.findRaw(type, id);
    }

    public List<JsonNode> history(String type, String id, Actor actor) {
        return jdbc.query("SELECT log_id,node_name,actor_id,actor_name,action_code,action_label,opinion,created_at FROM feikong_approval_log WHERE organization_id=? AND document_type=? AND document_id=? ORDER BY created_at,log_id",
                (rs, index) -> {
                    ObjectNode row = jsons.mapper().createObjectNode(); row.put("id", rs.getLong("log_id"));
                    row.put("nodeCode", rs.getString("node_name")); row.put("actorId", rs.getString("actor_id")); row.put("actorName", rs.getString("actor_name"));
                    row.put("actionCode", rs.getString("action_code")); row.put("actionName", rs.getString("action_label")); row.put("opinion", rs.getString("opinion"));
                    row.put("createdAt", rs.getTimestamp("created_at").toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))); return row;
                }, actor.organizationId(), type, id);
    }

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

    private void createTasks(String instanceId, String type, String documentId, int index, JsonNode step, Actor actor) {
        List<String> roles = new ArrayList<>();
        if ("sign".equals(step.path("type").asText()) && step.path("roles").isArray()) step.path("roles").forEach(role -> roles.add(role.asText()));
        else roles.add(step.path("role").asText(""));
        if (roles.stream().anyMatch(String::isBlank)) throw ApiException.conflict("审批节点没有设置处理角色：" + step.path("name").asText());
        for (String role : roles) {
            Assignee assignee = assignee(role, actor);
            jdbc.update("INSERT INTO feikong_approval_task(task_id,organization_id,instance_id,document_type,document_id,step_index,node_id,node_name,assigned_role,assigned_user_id,assigned_user_name,task_status) VALUES(?,?,?,?,?,?,?,?,?,?,?, 'PENDING')",
                    UUID.randomUUID().toString(), actor.organizationId(), instanceId, type, documentId, index, step.path("id").asText(), step.path("name").asText(), role, assignee.id(), assignee.name());
        }
    }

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

    private boolean stepComplete(String instanceId, int stepIndex, JsonNode step) {
        if ("sign".equals(step.path("type").asText()) && "any".equalsIgnoreCase(step.path("rule").asText("all"))) {
            jdbc.update("UPDATE feikong_approval_task SET task_status='SKIPPED',handled_at=CURRENT_TIMESTAMP(3) WHERE instance_id=? AND step_index=? AND task_status='PENDING'", instanceId, stepIndex);
            return true;
        }
        Integer pending = jdbc.queryForObject("SELECT COUNT(*) FROM feikong_approval_task WHERE instance_id=? AND step_index=? AND task_status='PENDING'", Integer.class, instanceId, stepIndex);
        return pending == null || pending == 0;
    }

    private int findStep(JsonNode steps, String nodeName) {
        for (int i = 0; i < steps.size(); i++) if (nodeName.equals(steps.get(i).path("name").asText()) || nodeName.equals(steps.get(i).path("id").asText())) return i;
        return -1;
    }

    private void insertLog(TaskState task, String type, String id, Actor actor, String code, String label, String opinion) {
        jdbc.update("INSERT INTO feikong_approval_log(organization_id,instance_id,document_type,document_id,task_id,step_index,node_name,actor_id,actor_name,action_code,action_label,opinion) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)",
                actor.organizationId(), task.instanceId(), type, id, task.taskId(), task.stepIndex(), task.nodeName(), actor.id(), actor.name(), code, label, opinion);
    }

    private JsonNode taskRow(ResultSet rs) throws SQLException {
        ObjectNode row = documentRow(rs, rs.getTimestamp("created_at"));
        row.put("taskId", rs.getString("task_id")); row.put("nodeCode", rs.getString("current_node"));
        if (hasColumn(rs, "assigned_role")) row.put("assignedRole", rs.getString("assigned_role"));
        if (hasColumn(rs, "action_label")) row.put("action", rs.getString("action_label"));
        if (hasColumn(rs, "handled_at") && rs.getTimestamp("handled_at") != null) row.put("handledAt", format(rs.getTimestamp("handled_at")));
        if (hasColumn(rs, "arrived_at")) row.put("currentNodeAt", format(rs.getTimestamp("arrived_at")));
        if (hasColumn(rs, "assigned_user_name")) {
            String name = rs.getString("assigned_user_name");
            if (name != null) { row.put("assigneeName", name); row.set("assigneeNames", jsons.mapper().createArrayNode().add(name)); }
        }
        if (hasColumn(rs, "flow_snapshot")) {
            JsonNode snapshot = jsons.parse(rs.getString("flow_snapshot"));
            if (snapshot.path("steps").isArray()) row.set("approvalFlow", snapshot.path("steps").deepCopy());
        }
        return row;
    }

    private ObjectNode documentRow(ResultSet rs, java.sql.Timestamp timestamp) throws SQLException {
        ObjectNode row = jsons.mapper().createObjectNode();
        row.put("id", rs.getString("document_id")); row.put("documentId", rs.getString("document_id")); row.put("documentNo", rs.getString("document_no"));
        row.put("documentType", rs.getString("document_type")); row.put("formId", rs.getString("form_id")); row.put("businessTypeId", rs.getString("business_type_id"));
        row.put("formVersionId", rs.getLong("form_version_id")); row.put("documentTypeName", rs.getString("document_type_name")); row.put("summary", rs.getString("summary"));
        row.put("status", rs.getString("status")); row.put("accountSetCode", rs.getString("account_set_code")); row.put("applicantId", rs.getString("applicant_id"));
        row.put("applicantName", rs.getString("applicant_name")); row.put("department", rs.getString("department")); row.put("totalAmount", rs.getBigDecimal("total_amount"));
        row.set("formData", jsons.parse(rs.getString("form_data")));
        if (timestamp != null) row.put("createdAt", format(timestamp));
        if (hasColumn(rs, "submitted_at") && rs.getTimestamp("submitted_at") != null) row.put("submittedAt", format(rs.getTimestamp("submitted_at")));
        return row;
    }

    private boolean hasColumn(ResultSet rs, String column) {
        try { rs.findColumn(column); return true; } catch (SQLException ignored) { return false; }
    }

    private String format(java.sql.Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    private record Assignee(String id, String name) { }
    private record TaskState(String taskId, String instanceId, int stepIndex, String nodeName, String assignedUserId,
                             String assignedRole, String status, JsonNode snapshot, int currentStep) { }
}
