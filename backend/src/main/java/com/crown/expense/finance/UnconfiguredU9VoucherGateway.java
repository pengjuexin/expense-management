package com.crown.expense.finance;

import com.crown.expense.common.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

@Component
public class UnconfiguredU9VoucherGateway implements U9VoucherGateway {
    @Override
    public JsonNode push(JsonNode voucher) {
        throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "U9/BBIP 凭证推送适配器尚未配置");
    }
}
