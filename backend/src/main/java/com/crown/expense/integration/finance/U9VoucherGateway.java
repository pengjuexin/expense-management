/**
 * 本模块的 U9VoucherGateway 源码定义。
 */
package com.crown.expense.integration.finance;

import com.fasterxml.jackson.databind.JsonNode;

public interface U9VoucherGateway {
    JsonNode push(JsonNode voucher);
}
