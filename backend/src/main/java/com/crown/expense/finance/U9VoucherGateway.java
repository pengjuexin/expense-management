package com.crown.expense.finance;

import com.fasterxml.jackson.databind.JsonNode;

public interface U9VoucherGateway {
    JsonNode push(JsonNode voucher);
}
