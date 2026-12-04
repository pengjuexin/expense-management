package com.crown.expense.service.document.workflow;
import com.crown.expense.security.Actor;
import com.crown.expense.common.PageResult;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
/** 单据跨域提交流程，由 DocumentWorkflowServiceImpl 实现。 */
public interface DocumentWorkflowService {
 List<JsonNode> list(String type, Actor actor); List<JsonNode> preapprovalOptions(Actor actor);
 PageResult<JsonNode> page(int pageNum, int pageSize, String type, Actor actor);
 JsonNode create(String type, JsonNode body, Actor actor); JsonNode get(String type,String id,Actor actor);
 JsonNode update(String type,String id,JsonNode body,Actor actor); void delete(String type,String id,Actor actor);
 List<JsonNode> projectLedger(Actor actor); List<JsonNode> approvalHistory(String type,String id,Actor actor);
 JsonNode submit(String type,String id,Actor actor); JsonNode requestChange(String type,String id,JsonNode body,Actor actor);
}
