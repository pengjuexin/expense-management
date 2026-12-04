/**
 * 租赁相关 HTTP 请求入口。
 */
package com.crown.expense.action.lease;

import com.crown.expense.service.lease.LeaseService;
import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.common.PageResult;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** HTTP Action adapter for lease endpoints. */
@RestController
@RequestMapping("/api/leases")
public class LeaseController {
    @Autowired
    private LeaseService leaseService;
    @Autowired
    private ActorProvider actors;

    @GetMapping
    /** 查询数据；关键参数：request。 */
    public ApiEnvelope<?> list(@RequestParam(required = false) Integer pageNum,
                               @RequestParam(required = false) Integer pageSize,
                               HttpServletRequest request) {
        var actor = actors.current(request);
        if (pageNum == null && pageSize == null) return ApiEnvelope.ok(leaseService.list(actor));
        return ApiEnvelope.ok(leaseService.page(pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize, actor));
    }

    @GetMapping("/{id}")
    /** 查询数据；关键参数：id、request。 */
    public ApiEnvelope<JsonNode> get(@PathVariable String id, HttpServletRequest request) {
        return ApiEnvelope.ok(leaseService.get(id, actors.current(request)));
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
