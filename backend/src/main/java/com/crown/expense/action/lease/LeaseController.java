/**
 * HTTP 请求入口：接收并校验请求参数，委托流程层处理后返回结果。
 */
package com.crown.expense.action.lease;

import com.crown.expense.process.lease.LeaseProcess;
import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** HTTP Action adapter for lease endpoints. */
@RestController
@RequestMapping("/api/leases")
public class LeaseController {
    private final LeaseProcess process;
    private final ActorProvider actors;

    public LeaseController(LeaseProcess process, ActorProvider actors) {
        this.process = process;
        this.actors = actors;
    }

    @GetMapping
    /** 查询数据；关键参数：request。 */
    public ApiEnvelope<List<JsonNode>> list(HttpServletRequest request) {
        return ApiEnvelope.ok(process.list(actors.current(request)));
    }

    @GetMapping("/{id}")
    /** 查询数据；关键参数：id、request。 */
    public ApiEnvelope<JsonNode> get(@PathVariable String id, HttpServletRequest request) {
        return ApiEnvelope.ok(process.get(id, actors.current(request)));
    }

    @PostMapping("/{id}/renewals")
    /** 执行业务处理；关键参数：id、body、request。 */
    public ApiEnvelope<JsonNode> renewal(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(process.renewal(id, body, actors.current(request)));
    }

    @PostMapping("/{id}/invoice-processes")
    /** 执行业务处理；关键参数：id、body、request。 */
    public ApiEnvelope<JsonNode> invoiceProcess(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(process.invoiceProcess(id, body, actors.current(request)));
    }
}
