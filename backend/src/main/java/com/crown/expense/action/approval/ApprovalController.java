/**
 * HTTP 请求入口：接收并校验请求参数，委托流程层处理后返回结果。
 */
package com.crown.expense.action.approval;

import com.crown.expense.process.approval.ApprovalProcess;
import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/approvals")
public class ApprovalController {
    private final ApprovalProcess process;
    private final ActorProvider actors;

    public ApprovalController(ApprovalProcess process, ActorProvider actors) {
        this.process = process;
        this.actors = actors;
    }

    @GetMapping("/{tab}")
    /** 查询数据；关键参数：tab、request。 */
    public ApiEnvelope<List<JsonNode>> list(@PathVariable String tab, HttpServletRequest request) {
        return ApiEnvelope.ok(process.list(tab, actors.current(request)));
    }

    @PostMapping("/{type}/{id}/actions")
    /** 执行业务处理；关键参数：type、id、body、request。 */
    public ApiEnvelope<JsonNode> act(@PathVariable String type, @PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(process.act(type.toUpperCase(), id, body, actors.current(request)));
    }
}
