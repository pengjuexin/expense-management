/**
 * 租赁请求流程编排。
 */
package com.crown.expense.service.lease;

import com.crown.expense.common.ApiException;
import com.crown.expense.common.PageResult;
import com.crown.expense.common.Jsons;
import com.crown.expense.service.resource.ResourceService;
import com.crown.expense.service.document.DocumentService;
import com.crown.expense.security.Actor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Coordinates lease actions with document workflows. */
@Service
public class LeaseServiceImpl implements LeaseService {
    private final ResourceService resources;
    private final DocumentService documents;
    private final Jsons jsons;

    public LeaseServiceImpl(ResourceService resources, DocumentService documents, Jsons jsons) {
        this.resources = resources;
        this.documents = documents;
        this.jsons = jsons;
    }

    /** 查询数据；关键参数：actor。 */
    public List<JsonNode> list(Actor actor) { return resources.list("lease", actor); }
    public PageResult<JsonNode> page(int pageNum, int pageSize, String store, String lessor, String invoice, String contractNo,
                                     String status, String range, Actor actor) {
        return resources.pageLease(pageNum, pageSize, store, lessor, invoice, contractNo, status, range, actor);
    }

    /** 查询数据；关键参数：id、actor。 */
    public JsonNode get(String id, Actor actor) {
        JsonNode lease = resources.get("lease", id, actor);
        if (lease == null) throw ApiException.notFound("租赁记录不存在");
        return lease;
    }

    @Transactional
    /** 执行业务处理；关键参数：id、body、actor。 */
    public JsonNode renewal(String id, JsonNode body, Actor actor) {
        JsonNode lease = get(id, actor);
        ObjectNode formData = jsons.object(body.path("renewal"));
        String storeName = jsons.text(lease, "storeName", jsons.text(lease, "name", "门店"));
        formData.put("summary", storeName + "租赁续租");
        formData.put("businessTypeName", "租金预付款申请单");
        formData.put("department", jsons.text(lease, "department", jsons.text(lease, "dept", "")));
        if (!formData.hasNonNull("sourcePreapprovalId")) formData.put("sourcePreapprovalId", jsons.text(lease, "preapprovalNo", ""));
        ObjectNode payload = jsons.mapper().createObjectNode(); payload.put("summary", formData.path("summary").asText());
        payload.put("formId", "rent-advance"); payload.put("businessTypeId", "rent-advance");
        payload.put("accountSetCode", jsons.text(lease, "accountSetCode", jsons.text(lease, "accountCode", "SET-04")));
        payload.set("formData", formData);
        return documents.create("ADVANCE", payload, actor);
    }

    @Transactional
    /** 执行业务处理；关键参数：id、body、actor。 */
    public JsonNode invoiceProcess(String id, JsonNode body, Actor actor) {
        JsonNode lease = get(id, actor);
        String prepaymentNo = jsons.text(body, "prepaymentDocumentNo", "");
        if (prepaymentNo.isBlank()) throw ApiException.badRequest("请选择关联预付款单");
        JsonNode prepayment = documents.findByDocumentNo("ADVANCE", prepaymentNo, actor.organizationId());
        ObjectNode formData = jsons.mapper().createObjectNode();
        String storeName = jsons.text(lease, "storeName", jsons.text(lease, "name", "门店"));
        formData.put("summary", storeName + "租金发票回收"); formData.put("businessTypeName", "租金回票");
        formData.put("department", jsons.text(lease, "department", jsons.text(lease, "dept", "")));
        formData.put("sourcePreapprovalId", prepayment.path("formData").path("sourcePreapprovalId").asText(""));
        formData.put("sourceAdvanceDocumentNo", prepaymentNo);
        formData.put("invoicePeriod", ""); formData.put("expectedInvoiceCount", 1);
        formData.put("prepaymentAmount", prepayment.path("totalAmount").decimalValue());
        formData.put("amount", prepayment.path("totalAmount").decimalValue());
        ObjectNode payload = jsons.mapper().createObjectNode(); payload.put("summary", formData.path("summary").asText());
        payload.put("formId", "rent-invoice"); payload.put("businessTypeId", "rent-invoice");
        payload.put("accountSetCode", prepayment.path("accountSetCode").asText(jsons.text(lease, "accountSetCode", "SET-04")));
        payload.set("formData", formData);
        return documents.create("REIMBURSEMENT", payload, actor);
    }
}
