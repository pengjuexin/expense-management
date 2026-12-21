/**
 * 租赁相关 HTTP 请求入口。
 */
package com.crown.expense.action.lease;

import com.crown.expense.service.lease.LeaseService;
import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.security.Actor;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import javax.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;


/** HTTP Action adapter for lease endpoints. */
@RestController
@RequestMapping("/api/leases")
public class LeaseAction {
    @Autowired
    private LeaseService leaseService;
    @Autowired
    private ActorProvider actors;

    @GetMapping
    /** 查询数据；关键参数：request。 */
    public ApiEnvelope<?> list(@RequestParam(required = false) Integer pageNum,
                               @RequestParam(required = false) Integer pageSize,
                               @RequestParam(required = false) String store,
                               @RequestParam(required = false) String lessor,
                               @RequestParam(required = false) String invoice,
                               @RequestParam(required = false) String contractNo,
                               @RequestParam(required = false) String status,
                               @RequestParam(required = false) String range,
                               HttpServletRequest request) {
        Actor actor = actors.current(request);
        return ApiEnvelope.ok(leaseService.page(pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize,
                store, lessor, invoice, contractNo, status, range, actor));
    }

    @GetMapping("/{id}")
    /** 查询数据；关键参数：id、request。 */
    public ApiEnvelope<JsonNode> get(@PathVariable String id, HttpServletRequest request) {
        return ApiEnvelope.ok(leaseService.get(id, actors.current(request)));
    }

    @GetMapping("/{id}/renewals/preview")
    public ApiEnvelope<JsonNode> renewalPreview(@PathVariable String id, HttpServletRequest request) {
        return ApiEnvelope.ok(leaseService.renewalPreview(id, actors.current(request)));
    }

    @GetMapping("/payment-reminders")
    public ApiEnvelope<List<JsonNode>> paymentReminders(HttpServletRequest request) {
        return ApiEnvelope.ok(leaseService.paymentReminders(actors.current(request)));
    }

    @PostMapping("/{id}/renewals")
    /** 执行业务处理；关键参数：id、body、request。 */
    public ApiEnvelope<JsonNode> renewal(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(leaseService.renewal(id, body, actors.current(request)));
    }

    @PostMapping("/{id}/invoice-processes")
    /** 执行业务处理；关键参数：id、body、request。 */
    public ApiEnvelope<JsonNode> invoiceProcess(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(leaseService.invoiceProcess(id, body, actors.current(request)));
    }
}
