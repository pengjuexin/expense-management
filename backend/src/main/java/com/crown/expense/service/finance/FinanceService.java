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
    PageResult<JsonNode> pageVouchers(int pageNum, int pageSize, String type, String summary, String department, String status, Actor actor);

    /** 执行业务处理；关键参数：type、id、actor。 */
    JsonNode preview(String type, String id, Actor actor);

    /** 保存凭证分录确认内容；关键参数：id、voucher、actor。 */
    JsonNode saveVoucher(String id, JsonNode voucher, Actor actor);

    /** 执行业务处理；关键参数：id、allowWithoutWireFee、actor。 */
    JsonNode push(String id, boolean allowWithoutWireFee, Actor actor);

    /** 执行业务处理；关键参数：body、actor。 */
    JsonNode verifyInvoices(JsonNode body, Actor actor);

    /** 执行业务处理；关键参数：body、actor。 */
    JsonNode recognizeInvoice(JsonNode body, Actor actor);

    /** 查询发票 OCR 识别结果；关键参数：body、actor。 */
    JsonNode queryInvoiceOcr(JsonNode body, Actor actor);

    /** 执行业务处理；关键参数：type、documentId、actor。 */
    void claimInvoices(String type, String documentId, Actor actor);

    /** 执行业务处理；关键参数：type、documentId、actor。 */
    void releaseInvoices(String type, String documentId, Actor actor);

    /** 创建或保存数据；关键参数：type、documentId、voucher。 */
    JsonNode saveGeneratedVoucher(String type, String documentId, JsonNode voucher);

    /** 单据提交后生成并保存凭证分录；事前审批不生成凭证。 */
    void generateForSubmittedDocument(String type, String documentId, Actor actor);
}
