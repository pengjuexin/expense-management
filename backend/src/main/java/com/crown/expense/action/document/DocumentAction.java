/**
 * 报销单和事前审批 HTTP 请求入口。
 */
package com.crown.expense.action.document;

import com.crown.expense.service.document.workflow.DocumentWorkflowService;
import com.crown.expense.service.document.DocumentQuery;
import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.common.PageResult;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class DocumentAction {
    @Autowired
    private ActorProvider actors;
    @Autowired
    private DocumentWorkflowService documentService;

    @GetMapping("/documents")
    /** 查询数据；筛选条件在服务端执行。 */
    public ApiEnvelope<?> list(@RequestParam(required = false) String type,
                               @RequestParam(required = false) String documentNo,
                               @RequestParam(required = false) String businessType,
                               @RequestParam(required = false) String summary,
                               @RequestParam(required = false) String status,
                               @RequestParam(required = false) Integer pageNum,
                               @RequestParam(required = false) Integer pageSize,
                               HttpServletRequest request) {
        DocumentQuery query = new DocumentQuery(type, documentNo, businessType, summary, status);
        return ApiEnvelope.ok(documentService.page(pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize, query, actors.current(request)));
    }

    @GetMapping("/documents/business-types")
    /** 当前用户产生的业务类型名称，供列表筛选。 */
    public ApiEnvelope<List<String>> businessTypes(@RequestParam(required = false) String type,
                                                   HttpServletRequest request) {
        return ApiEnvelope.ok(documentService.distinctBusinessTypes(
                DocumentQuery.of(type), actors.current(request)));
    }

    @GetMapping("/documents/preapproval-access")
    public ApiEnvelope<Boolean> preapprovalAccess(HttpServletRequest request) {
        return ApiEnvelope.ok(documentService.canReadAllPreapprovals(actors.current(request)));
    }

    @GetMapping("/documents/preapproval-options")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<List<JsonNode>> preapprovalOptions(@RequestParam(required = false) List<String> formIds,
                                                          HttpServletRequest request) {
        return ApiEnvelope.ok(documentService.preapprovalOptions(actors.current(request), formIds));
    }

    @PostMapping("/documents/{type}")
    /** 创建或保存数据；关键参数：type、body、request。 */
    public ApiEnvelope<JsonNode> create(@PathVariable String type, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(documentService.create(type.toUpperCase(), body, actors.current(request)));
    }

    @GetMapping("/documents/{type}/{id}")
    /** 查询数据；关键参数：type、id、request。 */
    public ApiEnvelope<JsonNode> get(@PathVariable String type, @PathVariable String id, HttpServletRequest request) {
        return ApiEnvelope.ok(documentService.get(type.toUpperCase(), id, actors.current(request)));
    }

    @GetMapping("/documents/{type}/{id}/flow-tracking")
    /** 查询单据审批流程跟踪；申请人或当前处理人可查看具体待审批人员。 */
    public ApiEnvelope<JsonNode> flowTracking(@PathVariable String type, @PathVariable String id, HttpServletRequest request) {
        return ApiEnvelope.ok(documentService.flowTracking(type.toUpperCase(), id, actors.current(request)));
    }

    @PutMapping("/documents/{type}/{id}")
    /** 更新数据；关键参数：type、id、body、request。 */
    public ApiEnvelope<JsonNode> update(@PathVariable String type, @PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(documentService.update(type.toUpperCase(), id, body, actors.current(request)));
    }

    @DeleteMapping("/documents/{type}/{id}")
    /** 删除数据；关键参数：type、id、request。 */
    public ApiEnvelope<Void> delete(@PathVariable String type, @PathVariable String id, HttpServletRequest request) {
        documentService.delete(type.toUpperCase(), id, actors.current(request)); return ApiEnvelope.ok(null);
    }

    @PostMapping("/documents/{type}/{id}/submit")
    /** 提交业务数据；关键参数：type、id、request。 */
    public ApiEnvelope<JsonNode> submit(@PathVariable String type, @PathVariable String id, HttpServletRequest request) {
        return ApiEnvelope.ok(documentService.submit(type.toUpperCase(), id, actors.current(request)));
    }

    @PostMapping("/documents/{type}/save-and-submit")
    public ApiEnvelope<JsonNode> createAndSubmit(@PathVariable String type, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(documentService.saveAndSubmit(type.toUpperCase(), null, body, actors.current(request)));
    }

    @PostMapping("/documents/{type}/{id}/save-and-submit")
    public ApiEnvelope<JsonNode> updateAndSubmit(@PathVariable String type, @PathVariable String id,
                                                 @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(documentService.saveAndSubmit(type.toUpperCase(), id, body, actors.current(request)));
    }

    @PostMapping("/documents/{type}/{id}/changes")
    /** 执行业务处理；关键参数：type、id、body、request。 */
    public ApiEnvelope<JsonNode> requestChange(@PathVariable String type, @PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(documentService.requestChange(type.toUpperCase(), id, body, actors.current(request)));
    }

    @GetMapping("/project-ledger")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<PageResult<JsonNode>> projectLedger(@RequestParam(required = false) Integer pageNum,
            @RequestParam(required = false) Integer pageSize, @RequestParam(required = false) String preapprovalNo,
            @RequestParam(required = false) String projectName,
            @RequestParam(required = false) String department, @RequestParam(required = false) String applicant,
            @RequestParam(required = false) String status, HttpServletRequest request) {
        return ApiEnvelope.ok(documentService.pageProjectLedger(pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize,
                preapprovalNo, projectName, department, applicant, status, actors.current(request)));
    }

    @GetMapping("/project-ledger/{documentId}")
    public ApiEnvelope<JsonNode> projectLedgerDetail(@PathVariable String documentId, HttpServletRequest request) {
        return ApiEnvelope.ok(documentService.projectLedgerDetail(documentId, actors.current(request)));
    }
}
