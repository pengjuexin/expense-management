/**
 * 发票 OCR 识别任务业务接口：登记识别任务、读取识别结果并执行定时查询。
 */
package com.crown.expense.service.invoice;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public interface InvoiceOcrTaskService {
    /** 登记一张发票附件的 OCR 识别任务。 */
    void submit(String organizationId, String attachmentId);

    /** 按附件读取当前组织的 OCR 任务及识别结果。 */
    List<JsonNode> results(String organizationId, List<String> attachmentIds);

    /** 查询已提交但未返回结果的 OCR 任务；没有待查询任务时不调用外部接口。 */
    int pollPending();
}
