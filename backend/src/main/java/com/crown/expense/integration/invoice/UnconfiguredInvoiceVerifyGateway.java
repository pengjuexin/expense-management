/**
 * 未配置外部发票查验服务时的适配器：明确返回未实现，避免启动失败。
 * 非模拟模式（app.invoice.verify.mock=false 或未配置）时生效。
 */
package com.crown.expense.integration.invoice;

import com.crown.expense.common.ApiException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.invoice.verify", name = "mock", havingValue = "false", matchIfMissing = true)
public class UnconfiguredInvoiceVerifyGateway implements InvoiceVerifyGateway {
    @Override
    public Outcome verify(InvoiceQuery invoice) {
        throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "发票查验外部服务适配器尚未配置");
    }
}
