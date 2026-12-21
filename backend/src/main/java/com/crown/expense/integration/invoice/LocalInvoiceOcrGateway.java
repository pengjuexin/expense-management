/**
 * 本地模拟发票 OCR 查询适配器：外部识别服务未接入时直接返回识别成功的模拟发票数据。
 */
package com.crown.expense.integration.invoice;



import java.util.stream.Collectors;
import com.crown.expense.common.Java8Compat;
import com.crown.expense.common.Jsons;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
public class LocalInvoiceOcrGateway implements InvoiceOcrGateway {
    private static final Logger log = LoggerFactory.getLogger(LocalInvoiceOcrGateway.class);
    private final Jsons jsons;

    public LocalInvoiceOcrGateway(Jsons jsons) {
        this.jsons = jsons;
    }

    @Override
    public List<OcrResult> query(List<String> attachmentIds) {
        log.warn("发票 OCR 查询运行在本地模拟模式，未调用外部识别服务，共 {} 张发票", attachmentIds.size());
        return attachmentIds.stream().map(this::mockResult).collect(Collectors.toList());
    }

    /** 依据附件标识生成稳定的模拟发票信息，保证同一附件重复查询结果一致。 */
    private OcrResult mockResult(String attachmentId) {
        ObjectNode item = jsons.mapper().createObjectNode();
        item.put("invoiceType", "04");
        item.put("invoiceCode", "42000000000000000000");
        String invoiceNo = "OCR" + attachmentId.replaceAll("[^0-9A-Za-z]", "");
        item.put("invoiceNo", invoiceNo.length() > 64 ? invoiceNo.substring(0, 64) : invoiceNo);
        item.put("taxRate", "6%");
        item.put("invoiceDate", LocalDate.now().toString());
        item.put("amount", new BigDecimal("106.00"));
        item.put("taxAmount", new BigDecimal("6.00"));
        item.put("netAmount", new BigDecimal("100.00"));
        item.put("checkCode", "123456");
        return new OcrResult(attachmentId, true, "PASSED", "OCR 识别成功（本地模拟）", Java8Compat.listOf(item));
    }
}
