/**
 * 本地模拟发票查验适配器：仅用于开发和自动化测试，不调用税局接口。
 * 通过 app.invoice.verify.mock=true 启用。
 */
package com.crown.expense.integration.invoice;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(prefix = "app.invoice.verify", name = "mock", havingValue = "true")
public class LocalInvoiceVerifyGateway implements InvoiceVerifyGateway {
    private static final Logger log = LoggerFactory.getLogger(LocalInvoiceVerifyGateway.class);

    @Override
    public List<Outcome> verify(List<InvoiceQuery> invoices) {
        log.warn("发票查验运行在本地模拟模式，未调用税局查验接口，共 {} 张发票", invoices.size());
        return invoices.stream()
                .map(invoice -> new Outcome(true, "本地模拟查验通过（未接入税局查验服务）"))
                .toList();
    }
}
