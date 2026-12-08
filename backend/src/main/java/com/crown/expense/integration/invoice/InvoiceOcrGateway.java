/**
 * 发票 OCR 识别结果查询外部服务适配接口。
 */
package com.crown.expense.integration.invoice;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public interface InvoiceOcrGateway {
    /**
     * 查询批次内发票的 OCR 识别结果。
     * completed=false 表示识别尚未完成，待下一次定时任务继续查询。
     */
    List<OcrResult> query(List<String> attachmentIds);

    record OcrResult(String attachmentId, boolean completed, String status, String message, List<JsonNode> items) { }
}
