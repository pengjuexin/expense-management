package com.crown.expense.lease;

import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.data.ResourceStore;
import com.crown.expense.document.DocumentService;
import com.crown.expense.security.Actor;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leases")
public class LeaseController {
    private final ResourceStore resources;
    private final DocumentService documents;
    private final Jsons jsons;
    private final ActorProvider actors;

    public LeaseController(ResourceStore resources, DocumentService documents, Jsons jsons, ActorProvider actors) {
        this.resources = resources; this.documents = documents; this.jsons = jsons; this.actors = actors;
    }

    @GetMapping
    public ApiEnvelope<List<JsonNode>> list(HttpServletRequest request) { return ApiEnvelope.ok(resources.list("lease", actors.current(request))); }

    @GetMapping("/{id}")
    public ApiEnvelope<JsonNode> get(@PathVariable String id, HttpServletRequest request) {
        JsonNode row = resources.get("lease", id, actors.current(request));
        if (row == null) throw ApiException.notFound("租赁记录不存在");
        return ApiEnvelope.ok(row);
    }

    @PostMapping("/{id}/renewals")
    @Transactional
    public ApiEnvelope<JsonNode> renewal(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        Actor actor = actors.current(request);
        JsonNode lease = resources.get("lease", id, actor);
        if (lease == null) throw ApiException.notFound("租赁记录不存在");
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
        return ApiEnvelope.ok(documents.create("ADVANCE", payload, actor));
    }

    @PostMapping("/{id}/invoice-processes")
    @Transactional
    public ApiEnvelope<JsonNode> invoiceProcess(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        Actor actor = actors.current(request);
        JsonNode lease = resources.get("lease", id, actor);
        if (lease == null) throw ApiException.notFound("租赁记录不存在");
        String prepaymentNo = jsons.text(body, "prepaymentDocumentNo", "");
        if (prepaymentNo.isBlank()) throw ApiException.badRequest("请选择关联预付款单");
        JsonNode prepayment = documents.findByDocumentNo("ADVANCE", prepaymentNo, actor.organizationId());
        ObjectNode formData = jsons.mapper().createObjectNode();
        String storeName = jsons.text(lease, "storeName", jsons.text(lease, "name", "门店"));
        formData.put("summary", storeName + "租金发票回收"); formData.put("businessTypeName", "租金、物业发票回收单");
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
        return ApiEnvelope.ok(documents.create("REIMBURSEMENT", payload, actor));
    }
}
