/**
 * 审批 HTTP 请求入口。
 */
package com.crown.expense.action.approval;

import com.crown.expense.service.approval.workflow.ApprovalWorkflowService;
import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.common.PageResult;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/approvals")
public class ApprovalAction {
    @Autowired
    private ApprovalWorkflowService approvalService;
    @Autowired
    private ActorProvider actors;

    @GetMapping("/{tab}")
    /** 查询数据；关键参数：tab、request。 */
    public ApiEnvelope<?> list(@PathVariable String tab,
                               @RequestParam(required = false) Integer pageNum,
                               @RequestParam(required = false) Integer pageSize,
                               @RequestParam(required = false) String documentNo,
                               @RequestParam(required = false) String businessType,
                               @RequestParam(required = false) String summary,
                               @RequestParam(required = false) String applicant,
                               @RequestParam(required = false) String status,
                               HttpServletRequest request) {
        return ApiEnvelope.ok(approvalService.page(tab, pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize,
                documentNo, businessType, summary, applicant, status, actors.current(request)));
    }

    @PostMapping("/{type}/{id}/actions")
    /** 执行业务处理；关键参数：type、id、body、request。 */
    public ApiEnvelope<JsonNode> act(@PathVariable String type, @PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(approvalService.act(type.toUpperCase(), id, body, actors.current(request)));
    }
}
