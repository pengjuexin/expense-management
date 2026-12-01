/**
 * HTTP 请求入口：接收并校验请求参数，委托流程层处理后返回结果。
 */
package com.crown.expense.action.document;

import com.crown.expense.process.document.DocumentProcess;
import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class DocumentController {
    private final ActorProvider actors;
    private final DocumentProcess process;

    public DocumentController(ActorProvider actors, DocumentProcess process) {
        this.actors = actors;
        this.process = process;
    }

    @GetMapping("/documents")
    /** 查询数据；关键参数：type、request。 */
    public ApiEnvelope<List<JsonNode>> list(@RequestParam(required = false) String type, HttpServletRequest request) {
        return ApiEnvelope.ok(process.list(type, actors.current(request)));
    }

    @GetMapping("/documents/preapproval-options")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<List<JsonNode>> preapprovalOptions(HttpServletRequest request) {
        return ApiEnvelope.ok(process.preapprovalOptions(actors.current(request)));
    }

    @PostMapping("/documents/{type}")
    /** 创建或保存数据；关键参数：type、body、request。 */
    public ApiEnvelope<JsonNode> create(@PathVariable String type, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(process.create(type.toUpperCase(), body, actors.current(request)));
    }

    @GetMapping("/documents/{type}/{id}")
    /** 查询数据；关键参数：type、id、request。 */
    public ApiEnvelope<JsonNode> get(@PathVariable String type, @PathVariable String id, HttpServletRequest request) {
        return ApiEnvelope.ok(process.get(type.toUpperCase(), id, actors.current(request)));
    }

    @PutMapping("/documents/{type}/{id}")
    /** 更新数据；关键参数：type、id、body、request。 */
    public ApiEnvelope<JsonNode> update(@PathVariable String type, @PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(process.update(type.toUpperCase(), id, body, actors.current(request)));
    }

    @DeleteMapping("/documents/{type}/{id}")
    /** 删除数据；关键参数：type、id、request。 */
    public ApiEnvelope<Void> delete(@PathVariable String type, @PathVariable String id, HttpServletRequest request) {
        process.delete(type.toUpperCase(), id, actors.current(request)); return ApiEnvelope.ok(null);
    }

    @PostMapping("/documents/{type}/{id}/submit")
    /** 提交业务数据；关键参数：type、id、request。 */
    public ApiEnvelope<JsonNode> submit(@PathVariable String type, @PathVariable String id, HttpServletRequest request) {
        return ApiEnvelope.ok(process.submit(type.toUpperCase(), id, actors.current(request)));
    }

    @PostMapping("/documents/{type}/{id}/changes")
    /** 执行业务处理；关键参数：type、id、body、request。 */
    public ApiEnvelope<JsonNode> requestChange(@PathVariable String type, @PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(process.requestChange(type.toUpperCase(), id, body, actors.current(request)));
    }

    @GetMapping("/project-ledger")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<List<JsonNode>> projectLedger(HttpServletRequest request) { return ApiEnvelope.ok(process.projectLedger(actors.current(request))); }

    @GetMapping("/approvals/{type}/{id}/history")
    /** 执行业务处理；关键参数：type、id、request。 */
    public ApiEnvelope<List<JsonNode>> approvalHistory(@PathVariable String type, @PathVariable String id, HttpServletRequest request) {
        return ApiEnvelope.ok(process.approvalHistory(type.toUpperCase(), id, actors.current(request)));
    }
}
