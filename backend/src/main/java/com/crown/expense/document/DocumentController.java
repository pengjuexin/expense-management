package com.crown.expense.document;

import com.crown.expense.approval.ApprovalService;
import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.finance.FinanceService;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class DocumentController {
    private final DocumentService documents;
    private final ApprovalService approvals;
    private final ActorProvider actors;
    private final JdbcTemplate jdbc;
    private final FinanceService finance;

    public DocumentController(DocumentService documents, ApprovalService approvals, ActorProvider actors, JdbcTemplate jdbc, FinanceService finance) {
        this.documents = documents;
        this.approvals = approvals;
        this.actors = actors;
        this.jdbc = jdbc;
        this.finance = finance;
    }

    @GetMapping("/documents")
    public ApiEnvelope<List<JsonNode>> list(@RequestParam(required = false) String type, HttpServletRequest request) {
        return ApiEnvelope.ok(documents.list(type, actors.current(request)));
    }

    @GetMapping("/documents/preapproval-options")
    public ApiEnvelope<List<JsonNode>> preapprovalOptions(HttpServletRequest request) {
        return ApiEnvelope.ok(documents.preapprovalOptions(actors.current(request)));
    }

    @PostMapping("/documents/{type}")
    public ApiEnvelope<JsonNode> create(@PathVariable String type, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(documents.create(type.toUpperCase(), body, actors.current(request)));
    }

    @GetMapping("/documents/{type}/{id}")
    public ApiEnvelope<JsonNode> get(@PathVariable String type, @PathVariable String id, HttpServletRequest request) {
        return ApiEnvelope.ok(documents.get(type.toUpperCase(), id, actors.current(request)));
    }

    @PutMapping("/documents/{type}/{id}")
    public ApiEnvelope<JsonNode> update(@PathVariable String type, @PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(documents.update(type.toUpperCase(), id, body, actors.current(request)));
    }

    @DeleteMapping("/documents/{type}/{id}")
    public ApiEnvelope<Void> delete(@PathVariable String type, @PathVariable String id, HttpServletRequest request) {
        documents.delete(type.toUpperCase(), id, actors.current(request)); return ApiEnvelope.ok(null);
    }

    @PostMapping("/documents/{type}/{id}/submit")
    @Transactional
    public ApiEnvelope<JsonNode> submit(@PathVariable String type, @PathVariable String id, HttpServletRequest request) {
        String documentType = type.toUpperCase(); var actor = actors.current(request);
        JsonNode document = documents.submit(documentType, id, actor);
        finance.claimInvoices(documentType, id, actor);
        approvals.start(documentType, id, actor);
        return ApiEnvelope.ok(documents.findRaw(documentType, id));
    }

    @PostMapping("/documents/{type}/{id}/changes")
    @Transactional
    public ApiEnvelope<JsonNode> requestChange(@PathVariable String type, @PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        String documentType = type.toUpperCase(); var actor = actors.current(request);
        JsonNode document = documents.requestChange(documentType, id, body, actor);
        approvals.start(documentType, id, actor);
        return ApiEnvelope.ok(documents.findRaw(documentType, id));
    }

    @GetMapping("/project-ledger")
    public ApiEnvelope<List<JsonNode>> projectLedger(HttpServletRequest request) { return ApiEnvelope.ok(documents.projectLedger(actors.current(request))); }

    @GetMapping("/approvals/{type}/{id}/history")
    public ApiEnvelope<List<JsonNode>> approvalHistory(@PathVariable String type, @PathVariable String id, HttpServletRequest request) {
        return ApiEnvelope.ok(approvals.history(type.toUpperCase(), id, actors.current(request)));
    }
}
