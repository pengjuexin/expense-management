package com.crown.expense.service.lease;

import com.crown.expense.security.Actor;
import com.crown.expense.common.PageResult;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;

/** 租赁业务操作，由 LeaseServiceImpl 实现。 */
public interface LeaseService {
    void syncApprovedPreapproval(JsonNode document, Actor actor);
    List<JsonNode> list(Actor actor);
    PageResult<JsonNode> page(int pageNum, int pageSize, String store, String lessor, String invoice, String contractNo,
                              String status, String range, Actor actor);
    JsonNode get(String id, Actor actor);
    JsonNode renewalPreview(String id, Actor actor);
    List<JsonNode> paymentReminders(Actor actor);
    JsonNode renewal(String id, JsonNode body, Actor actor);
    JsonNode invoiceProcess(String id, JsonNode body, Actor actor);
}
