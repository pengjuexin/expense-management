/**
 * 发票查验外部服务适配接口。
 */
package com.crown.expense.integration.invoice;

public interface InvoiceVerifyGateway {
    /** 单张发票查验请求参数，日期格式为 yyyy-MM-dd。 */
    record InvoiceQuery(String invoiceCode, String invoiceNo, String invoiceDate, String amount, String checkCode) { }

    /** 单张发票查验结果。 */
    record Outcome(boolean passed, String message) { }

    /** 查验单张发票；批量场景由调用方并发发起多次单张查验。 */
    Outcome verify(InvoiceQuery invoice);
}
