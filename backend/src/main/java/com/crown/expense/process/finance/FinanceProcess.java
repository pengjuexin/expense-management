/**
 * 请求流程编排：连接请求入口与业务服务，组织单次业务操作。
 */
package com.crown.expense.process.finance;

import com.crown.expense.service.finance.AttachmentService;
import com.crown.expense.service.finance.FinanceService;
import com.fasterxml.jackson.databind.JsonNode;
import com.crown.expense.security.Actor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/** Application boundary for finance and attachment use cases. */
@Service
public class FinanceProcess {
    private final FinanceService finance;
    private final AttachmentService attachments;

    public FinanceProcess(FinanceService finance, AttachmentService attachments) {
        this.finance = finance;
        this.attachments = attachments;
    }

    /** 执行业务处理；关键参数：actor。 */
    public List<JsonNode> vouchers(Actor actor) { return finance.vouchers(actor); }
    /** 执行业务处理；关键参数：type、documentId、actor。 */
    public JsonNode preview(String type, String documentId, Actor actor) { return finance.preview(type, documentId, actor); }
    /** 执行业务处理；关键参数：voucherId、actor。 */
    public JsonNode push(String voucherId, Actor actor) { return finance.push(voucherId, actor); }
    /** 执行业务处理；关键参数：request、actor。 */
    public JsonNode verifyInvoices(JsonNode request, Actor actor) { return finance.verifyInvoices(request, actor); }
    /** 执行业务处理；关键参数：request、actor。 */
    public JsonNode recognizeInvoice(JsonNode request, Actor actor) { return finance.recognizeInvoice(request, actor); }
    /** 执行业务处理；关键参数：file、actor。 */
    public Map<String, Object> upload(MultipartFile file, Actor actor) throws IOException { return attachments.upload(file, actor); }
    /** 执行业务处理；关键参数：id、actor。 */
    public AttachmentService.Download download(String id, Actor actor) { return attachments.download(id, actor); }
}
