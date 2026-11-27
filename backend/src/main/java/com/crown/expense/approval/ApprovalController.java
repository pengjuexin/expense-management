package com.crown.expense.approval;

import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/approvals")
public class ApprovalController {
    private final ApprovalService approvals;
    private final ActorProvider actors;

    public ApprovalController(ApprovalService approvals, ActorProvider actors) {
        this.approvals = approvals;
        this.actors = actors;
    }

    @GetMapping("/{tab}")
    public ApiEnvelope<List<JsonNode>> list(@PathVariable String tab, HttpServletRequest request) {
        return ApiEnvelope.ok(approvals.list(tab, actors.current(request)));
    }

    @PostMapping("/{type}/{id}/actions")
    public ApiEnvelope<JsonNode> act(@PathVariable String type, @PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(approvals.act(type.toUpperCase(), id, body, actors.current(request)));
    }
}
