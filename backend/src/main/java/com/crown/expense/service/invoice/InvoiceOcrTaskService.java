/**
 * 发票 OCR 识别任务业务接口：登记识别任务、读取识别结果，并由前端轮询触发外部查询。
 */
package com.crown.expense.service.invoice;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public interface InvoiceOcrTaskService {
    /** 登记一张发票附件的 OCR 识别任务。 */
    void submit(String organizationId, String attachmentId);

    /** 按附件读取当前组织的 OCR 任务及识别结果。 */
    List<JsonNode> results(String organizationId, List<String> attachmentIds);

    /**
     * 前端轮询入口：对当前组织、已到查询时间且未完成的任务调用一次外部 OCR，
     * 然后返回这些附件的最新状态。
     */
    List<JsonNode> refresh(String organizationId, List<String> attachmentIds);
}
