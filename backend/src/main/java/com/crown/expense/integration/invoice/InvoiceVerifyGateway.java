/**
 * 发票查验外部服务适配接口。
 */
package com.crown.expense.integration.invoice;

import java.util.List;

public interface InvoiceVerifyGateway {
    /** 单张发票查验请求参数，日期格式为 yyyy-MM-dd。 */
    record InvoiceQuery(String invoiceCode, String invoiceNo, String invoiceDate, String amount, String checkCode) { }

    /** 单张发票查验结果。 */
    record Outcome(boolean passed, String message) { }

    /**
     * 批量查验发票。实现方可根据数量选择单张查验或批量申请/结果查询接口。
     * 返回顺序必须与入参一致。
     */
    List<Outcome> verify(List<InvoiceQuery> invoices);
}
