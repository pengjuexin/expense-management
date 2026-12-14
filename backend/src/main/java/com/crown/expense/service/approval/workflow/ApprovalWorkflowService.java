package com.crown.expense.service.approval.workflow;
import com.crown.expense.security.Actor;
import com.crown.expense.common.PageResult;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
/** 审批工作流业务操作，由 ApprovalWorkflowServiceImpl 实现。 */
public interface ApprovalWorkflowService {
 List<JsonNode> list(String tab, Actor actor);
 PageResult<JsonNode> page(String tab, int pageNum, int pageSize, String documentNo, String businessType,
                           String summary, String applicant, String status, Actor actor);
 List<JsonNode> history(String type, String id, Actor actor);
 void start(String type, String documentId, JsonNode document, Actor actor);
 JsonNode act(String type, String id, JsonNode body, Actor actor);
}
