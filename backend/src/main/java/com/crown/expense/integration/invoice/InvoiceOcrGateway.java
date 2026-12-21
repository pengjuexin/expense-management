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

    final class OcrResult {
        private final String attachmentId;
        private final boolean completed;
        private final String status;
        private final String message;
        private final List<JsonNode> items;

        public OcrResult(String attachmentId, boolean completed, String status, String message, List<JsonNode> items) {
            this.attachmentId = attachmentId;
            this.completed = completed;
            this.status = status;
            this.message = message;
            this.items = items;
        }

        public String attachmentId() { return attachmentId; }

        public boolean completed() { return completed; }

        public String status() { return status; }

        public String message() { return message; }

        public List<JsonNode> items() { return items; }
    }
}
