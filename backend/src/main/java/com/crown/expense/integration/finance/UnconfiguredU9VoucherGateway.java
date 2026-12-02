/**
 * 本模块的 UnconfiguredU9VoucherGateway 源码定义。
 */
package com.crown.expense.integration.finance;

import com.crown.expense.common.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class UnconfiguredU9VoucherGateway implements U9VoucherGateway {
    @Override
    /** 执行业务处理；关键参数：voucher。 */
    public JsonNode push(JsonNode voucher) {
        throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "U9/BBIP 凭证推送适配器尚未配置");
    }
}
