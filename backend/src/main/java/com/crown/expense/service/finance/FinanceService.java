/**
 * 业务服务接口：定义财务域（凭证、发票）的业务操作契约，由 FinanceServiceImpl 实现。
 */
package com.crown.expense.service.finance;

import com.crown.expense.security.Actor;
import com.crown.expense.common.PageResult;
import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public interface FinanceService {
    /** 执行业务处理；关键参数：actor。 */
    List<JsonNode> vouchers(Actor actor);
    PageResult<JsonNode> pageVouchers(int pageNum, int pageSize, Actor actor);

    /** 执行业务处理；关键参数：type、id、actor。 */
    JsonNode preview(String type, String id, Actor actor);

    /** 执行业务处理；关键参数：id、actor。 */
    JsonNode push(String id, Actor actor);

    /** 执行业务处理；关键参数：body、actor。 */
    JsonNode verifyInvoices(JsonNode body, Actor actor);

    /** 执行业务处理；关键参数：body、actor。 */
    JsonNode recognizeInvoice(JsonNode body, Actor actor);

    /** 执行业务处理；关键参数：type、documentId、actor。 */
    void claimInvoices(String type, String documentId, Actor actor);

    /** 执行业务处理；关键参数：type、documentId、actor。 */
    void releaseInvoices(String type, String documentId, Actor actor);

    /** 创建或保存数据；关键参数：type、documentId、voucher。 */
    JsonNode saveGeneratedVoucher(String type, String documentId, JsonNode voucher);
}
