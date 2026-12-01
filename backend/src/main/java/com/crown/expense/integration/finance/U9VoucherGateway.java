/**
 * 项目源码模块：实现文件名所示的页面、组件或基础功能。
 */
package com.crown.expense.integration.finance;

import com.fasterxml.jackson.databind.JsonNode;

public interface U9VoucherGateway {
    JsonNode push(JsonNode voucher);
}
