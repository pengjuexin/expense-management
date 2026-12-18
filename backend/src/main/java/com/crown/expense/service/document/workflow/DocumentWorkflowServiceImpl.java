/**
 * 报销单请求流程编排和事务边界。
 */
package com.crown.expense.service.document.workflow;

import com.crown.expense.service.document.DocumentQuery;
import com.crown.expense.service.document.DocumentService;
import com.crown.expense.common.PageResult;
import com.crown.expense.service.approval.workflow.ApprovalWorkflowService;
import com.crown.expense.service.finance.FinanceService;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Coordinates transactional document workflows across business services. */
@Service
public class DocumentWorkflowServiceImpl implements DocumentWorkflowService {
    private final DocumentService documents;
    private final ApprovalWorkflowService approvals;
    private final FinanceService finance;

    public DocumentWorkflowServiceImpl(DocumentService documents, ApprovalWorkflowService approvals, FinanceService finance) {
        this.documents = documents;
        this.approvals = approvals;
        this.finance = finance;
    }

    /** 查询数据；关键参数：query、actor。 */
    public java.util.List<JsonNode> list(DocumentQuery query, Actor actor) { return documents.list(query, actor); }

    public java.util.List<String> distinctBusinessTypes(DocumentQuery query, Actor actor) {
        return documents.distinctBusinessTypes(query, actor);
    }

    public PageResult<JsonNode> page(int pageNum, int pageSize, DocumentQuery query, Actor actor) {
        return documents.page(pageNum, pageSize, query, actor);
    }

    /** 执行业务处理；关键参数：actor。 */
    public java.util.List<JsonNode> preapprovalOptions(Actor actor) { return documents.preapprovalOptions(actor); }

    @Override
    public boolean canReadAllPreapprovals(Actor actor) { return documents.canReadAllPreapprovals(actor); }

    /** 创建或保存数据；关键参数：type、body、actor。 */
    public JsonNode create(String type, JsonNode body, Actor actor) { return documents.create(type, body, actor); }

    /** 查询数据；关键参数：type、id、actor。 */
    public JsonNode get(String type, String id, Actor actor) { return documents.get(type, id, actor); }

    /** 查询单据审批流程跟踪数据。 */
    public JsonNode flowTracking(String type, String id, Actor actor) { return documents.flowTracking(type, id, actor); }

    /** 更新数据；关键参数：type、id、body、actor。 */
    public JsonNode update(String type, String id, JsonNode body, Actor actor) { return documents.update(type, id, body, actor); }

    /** 删除数据；关键参数：type、id、actor。 */
    public void delete(String type, String id, Actor actor) { documents.delete(type, id, actor); }

    /** 执行业务处理；关键参数：actor。 */
    public java.util.List<JsonNode> projectLedger(Actor actor) { return documents.projectLedger(actor); }

    public PageResult<JsonNode> pageProjectLedger(int pageNum, int pageSize, String preapprovalNo, String projectName, String department, String applicant, String status, Actor actor) {
        return documents.pageProjectLedger(pageNum, pageSize, preapprovalNo, projectName, department, applicant, status, actor);
    }

    public JsonNode projectLedgerDetail(String documentId, Actor actor) { return documents.projectLedgerDetail(documentId, actor); }

    @Transactional
    /** 提交业务数据；关键参数：type、id、actor。 */
    public JsonNode submit(String type, String id, Actor actor) {
        return startApproval(type, documents.submit(type, id, actor), actor);
    }

    @Override
    @Transactional
    public JsonNode saveAndSubmit(String type, String id, JsonNode body, Actor actor) {
        JsonNode saved = id == null ? documents.create(type, body, actor) : documents.update(type, id, body, actor);
        return startApproval(type, documents.submitSaved(type, saved, actor), actor);
    }

    private JsonNode startApproval(String type, JsonNode document, Actor actor) {
        String id = document.path("documentId").asText();
        finance.claimInvoices(type, id, document.path("formData"), actor);
        approvals.start(type, id, document, actor);
        return document;
    }

    @Transactional
    /** 执行业务处理；关键参数：type、id、body、actor。 */
    public JsonNode requestChange(String type, String id, JsonNode body, Actor actor) {
        JsonNode document = documents.requestChange(type, id, body, actor);
        approvals.start(type, id, document, actor);
        return document;
    }
}
