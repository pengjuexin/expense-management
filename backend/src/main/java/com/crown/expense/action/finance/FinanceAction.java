/**
 * 财务与凭证 HTTP 请求入口。
 */
package com.crown.expense.action.finance;

import com.crown.expense.service.finance.FinanceService;
import com.crown.expense.service.finance.AttachmentService;
import com.crown.expense.service.resource.ResourceService;
import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.common.PageResult;
import com.crown.expense.common.ApiException;
import com.crown.expense.security.Actor;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class FinanceAction {
    @Autowired
    private FinanceService finance;
    @Autowired
    private AttachmentService attachments;
    @Autowired
    private ActorProvider actors;
    @Autowired
    private ResourceService resources;

    @GetMapping("/finance/reviews")
    public ApiEnvelope<?> reviews(@RequestParam(required = false) Integer pageNum, @RequestParam(required = false) Integer pageSize,
                                  @RequestParam(required = false) String keyword, HttpServletRequest request) {
        return ApiEnvelope.ok(resources.page("finance-review", pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize,
                keyword, null, null, actors.current(request)));
    }

    @GetMapping("/finance/payments")
    public ApiEnvelope<?> payments(@RequestParam(required = false) Integer pageNum, @RequestParam(required = false) Integer pageSize,
                                   @RequestParam(required = false) String keyword, HttpServletRequest request) {
        return ApiEnvelope.ok(resources.page("finance-payment", pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize,
                keyword, null, null, actors.current(request)));
    }

    @GetMapping("/finance/vouchers")
    /** 执行业务处理；关键参数：request。 */
    public ApiEnvelope<?> vouchers(@RequestParam(required = false) Integer pageNum,
                                   @RequestParam(required = false) Integer pageSize,
                                   @RequestParam(required = false) String type,
                                   @RequestParam(required = false) String summary,
                                   @RequestParam(required = false) String department,
                                   @RequestParam(required = false) String status,
                                   HttpServletRequest request) {
        Actor actor = actors.current(request);
        return ApiEnvelope.ok(finance.pageVouchers(pageNum == null ? 1 : pageNum, pageSize == null ? 10 : pageSize,
                type, summary, department, status, actor));
    }

    @GetMapping("/finance/vouchers/preview")
    /** 执行业务处理；关键参数：documentType、documentId、request。 */
    public ApiEnvelope<JsonNode> preview(@RequestParam String documentType, @RequestParam String documentId, HttpServletRequest request) {
        return ApiEnvelope.ok(finance.preview(documentType.toUpperCase(), documentId, actors.current(request)));
    }

    @PutMapping("/finance/vouchers/{id}")
    /** 保存凭证分录确认内容。 */
    public ApiEnvelope<JsonNode> saveVoucher(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(finance.saveVoucher(id, body, actors.current(request)));
    }

    @PostMapping("/finance/vouchers/{id}/actions")
    /** 执行业务处理；关键参数：id、body、request。 */
    public ApiEnvelope<JsonNode> voucherAction(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        Actor actor = actors.current(request);
        if (!"push".equalsIgnoreCase(body.path("action").asText())) throw ApiException.badRequest("不支持的凭证操作");
        return ApiEnvelope.ok(finance.push(id, body.path("allowWithoutWireFee").asBoolean(false), actor));
    }

    @PostMapping(value = "/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    /** 执行业务处理；关键参数：file、request。 */
    public ApiEnvelope<Map<String, Object>> upload(@RequestPart("file") MultipartFile file, HttpServletRequest request) throws IOException {
        return ApiEnvelope.ok(attachments.upload(file, actors.current(request)));
    }

    @GetMapping("/attachments/{id}")
    /** 执行业务处理；关键参数：id、request。 */
    public ResponseEntity<Resource> download(@PathVariable String id, HttpServletRequest request) {
        AttachmentService.Download attachment = attachments.download(id, actors.current(request));
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + java.net.URLEncoder.encode(attachment.name(), java.nio.charset.StandardCharsets.UTF_8))
                .contentType(MediaType.parseMediaType(attachment.contentType())).body(new FileSystemResource(attachment.file()));
    }

    @PostMapping("/finance/invoices/verify")
    /** 执行业务处理；关键参数：body、request。 */
    public ApiEnvelope<JsonNode> verifyInvoices(@RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(finance.verifyInvoices(body, actors.current(request)));
    }

    @PostMapping("/finance/invoices/recognize")
    /** 执行业务处理；关键参数：body、request。 */
    public ApiEnvelope<JsonNode> recognizeInvoice(@RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(finance.recognizeInvoice(body, actors.current(request)));
    }

    @PostMapping("/finance/invoices/ocr-tasks")
    /** 查询发票 OCR 识别结果；关键参数：body、request。 */
    public ApiEnvelope<JsonNode> queryInvoiceOcr(@RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(finance.queryInvoiceOcr(body, actors.current(request)));
    }

}
