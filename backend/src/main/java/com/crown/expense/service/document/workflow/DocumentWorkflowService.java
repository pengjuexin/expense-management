package com.crown.expense.service.document.workflow;
import com.crown.expense.security.Actor;
import com.crown.expense.common.PageResult;
import com.crown.expense.service.document.DocumentQuery;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
/** 单据跨域提交流程，由 DocumentWorkflowServiceImpl 实现。 */
public interface DocumentWorkflowService {
 List<JsonNode> list(DocumentQuery query, Actor actor); List<JsonNode> preapprovalOptions(Actor actor);
 boolean canReadAllPreapprovals(Actor actor);
 List<String> distinctBusinessTypes(DocumentQuery query, Actor actor);
 PageResult<JsonNode> page(int pageNum, int pageSize, DocumentQuery query, Actor actor);
 JsonNode create(String type, JsonNode body, Actor actor); JsonNode get(String type,String id,Actor actor);
 JsonNode flowTracking(String type,String id,Actor actor);
 JsonNode update(String type,String id,JsonNode body,Actor actor); void delete(String type,String id,Actor actor);
 List<JsonNode> projectLedger(Actor actor);
 PageResult<JsonNode> pageProjectLedger(int pageNum, int pageSize, String preapprovalNo, String projectName, String department, String applicant, String status, Actor actor);
 JsonNode projectLedgerDetail(String documentId, Actor actor);
 JsonNode submit(String type,String id,Actor actor);
 JsonNode saveAndSubmit(String type, String id, JsonNode body, Actor actor);
 JsonNode requestChange(String type,String id,JsonNode body,Actor actor);
}
