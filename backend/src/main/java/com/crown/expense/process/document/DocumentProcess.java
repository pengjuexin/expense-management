/**
 * 请求流程编排：连接请求入口与业务服务，组织单次业务操作。
 */
package com.crown.expense.process.document;

import com.crown.expense.service.document.DocumentService;
import com.crown.expense.process.approval.ApprovalProcess;
import com.crown.expense.service.finance.FinanceService;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Coordinates transactional document workflows across business services. */
@Service
public class DocumentProcess {
    private final DocumentService documents;
    private final ApprovalProcess approvals;
    private final FinanceService finance;

    public DocumentProcess(DocumentService documents, ApprovalProcess approvals, FinanceService finance) {
        this.documents = documents;
        this.approvals = approvals;
        this.finance = finance;
    }

    /** 查询数据；关键参数：type、actor。 */
    public java.util.List<JsonNode> list(String type, Actor actor) { return documents.list(type, actor); }

    /** 执行业务处理；关键参数：actor。 */
    public java.util.List<JsonNode> preapprovalOptions(Actor actor) { return documents.preapprovalOptions(actor); }

    /** 创建或保存数据；关键参数：type、body、actor。 */
    public JsonNode create(String type, JsonNode body, Actor actor) { return documents.create(type, body, actor); }

    /** 查询数据；关键参数：type、id、actor。 */
    public JsonNode get(String type, String id, Actor actor) { return documents.get(type, id, actor); }

    /** 更新数据；关键参数：type、id、body、actor。 */
    public JsonNode update(String type, String id, JsonNode body, Actor actor) { return documents.update(type, id, body, actor); }

    /** 删除数据；关键参数：type、id、actor。 */
    public void delete(String type, String id, Actor actor) { documents.delete(type, id, actor); }

    /** 执行业务处理；关键参数：actor。 */
    public java.util.List<JsonNode> projectLedger(Actor actor) { return documents.projectLedger(actor); }

    /** 执行业务处理；关键参数：type、id、actor。 */
    public java.util.List<JsonNode> approvalHistory(String type, String id, Actor actor) { return approvals.history(type, id, actor); }

    @Transactional
    /** 提交业务数据；关键参数：type、id、actor。 */
    public JsonNode submit(String type, String id, Actor actor) {
        documents.submit(type, id, actor);
        finance.claimInvoices(type, id, actor);
        approvals.start(type, id, actor);
        return documents.findRaw(type, id);
    }

    @Transactional
    /** 执行业务处理；关键参数：type、id、body、actor。 */
    public JsonNode requestChange(String type, String id, JsonNode body, Actor actor) {
        documents.requestChange(type, id, body, actor);
        approvals.start(type, id, actor);
        return documents.findRaw(type, id);
    }
}
