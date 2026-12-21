/**
 * 发票查验外部服务适配接口。
 */
package com.crown.expense.integration.invoice;

public interface InvoiceVerifyGateway {
    /** 单张发票查验请求参数，日期格式为 yyyy-MM-dd。 */
    final class InvoiceQuery {
        private final String invoiceCode;
        private final String invoiceNo;
        private final String invoiceDate;
        private final String amount;
        private final String checkCode;

        public InvoiceQuery(String invoiceCode, String invoiceNo, String invoiceDate, String amount, String checkCode) {
            this.invoiceCode = invoiceCode;
            this.invoiceNo = invoiceNo;
            this.invoiceDate = invoiceDate;
            this.amount = amount;
            this.checkCode = checkCode;
        }

        public String invoiceCode() { return invoiceCode; }

        public String invoiceNo() { return invoiceNo; }

        public String invoiceDate() { return invoiceDate; }

        public String amount() { return amount; }

        public String checkCode() { return checkCode; }
    }

    /** 单张发票查验结果。 */
    final class Outcome {
        private final boolean passed;
        private final String message;

        public Outcome(boolean passed, String message) {
            this.passed = passed;
            this.message = message;
        }

        public boolean passed() { return passed; }

        public String message() { return message; }
    }

    /** 查验单张发票；批量场景由调用方并发发起多次单张查验。 */
    Outcome verify(InvoiceQuery invoice);
}
