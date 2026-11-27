package com.crown.expense.finance;

import com.crown.expense.common.ApiEnvelope;
import com.crown.expense.common.ApiException;
import com.crown.expense.common.Jsons;
import com.crown.expense.security.Actor;
import com.crown.expense.security.ActorProvider;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class FinanceController {
    private final FinanceService finance;
    private final JdbcTemplate jdbc;
    private final Jsons jsons;
    private final ActorProvider actors;
    private final Path storageDirectory;

    public FinanceController(FinanceService finance, JdbcTemplate jdbc, Jsons jsons, ActorProvider actors,
                             @Value("${app.storage.local-directory:./data/attachments}") String storageDirectory) {
        this.finance = finance; this.jdbc = jdbc; this.jsons = jsons; this.actors = actors;
        this.storageDirectory = Path.of(storageDirectory).toAbsolutePath().normalize();
    }

    @GetMapping("/finance/vouchers")
    public ApiEnvelope<List<JsonNode>> vouchers(HttpServletRequest request) { return ApiEnvelope.ok(finance.vouchers(actors.current(request))); }

    @GetMapping("/finance/vouchers/preview")
    public ApiEnvelope<JsonNode> preview(@RequestParam String documentType, @RequestParam String documentId, HttpServletRequest request) {
        return ApiEnvelope.ok(finance.preview(documentType.toUpperCase(), documentId, actors.current(request)));
    }

    @PostMapping("/finance/vouchers/{id}/actions")
    public ApiEnvelope<JsonNode> voucherAction(@PathVariable String id, @RequestBody JsonNode body, HttpServletRequest request) {
        Actor actor = actors.current(request);
        if (!"push".equalsIgnoreCase(body.path("action").asText())) throw ApiException.badRequest("不支持的凭证操作");
        return ApiEnvelope.ok(finance.push(id, actor));
    }

    @PostMapping(value = "/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiEnvelope<Map<String, Object>> upload(@RequestPart("file") MultipartFile file, HttpServletRequest request) throws IOException {
        Actor actor = actors.current(request);
        if (file.isEmpty()) throw ApiException.badRequest("请选择要上传的文件");
        String id = UUID.randomUUID().toString();
        String originalName = Path.of(file.getOriginalFilename() == null ? "attachment" : file.getOriginalFilename()).getFileName().toString();
        String suffix = originalName.contains(".") ? originalName.substring(originalName.lastIndexOf('.')) : "";
        String storageKey = id + suffix;
        Files.createDirectories(storageDirectory);
        Path destination = storageDirectory.resolve(storageKey).normalize();
        if (!destination.startsWith(storageDirectory)) throw ApiException.badRequest("非法文件名");
        file.transferTo(destination);
        jdbc.update("INSERT INTO feikong_attachment(attachment_id,organization_id,original_name,content_type,size_bytes,storage_key,uploaded_by) VALUES(?,?,?,?,?,?,?)",
                id, actor.organizationId(), originalName, file.getContentType(), file.getSize(), storageKey, actor.id());
        return ApiEnvelope.ok(Map.of("attachmentId", id, "id", id, "name", originalName, "size", file.getSize(),
                "type", file.getContentType() == null ? "application/octet-stream" : file.getContentType(), "url", "/api/attachments/" + id));
    }

    @GetMapping("/attachments/{id}")
    public ResponseEntity<Resource> download(@PathVariable String id, HttpServletRequest request) {
        actors.current(request);
        Actor actor = actors.current(request);
        List<AttachmentRow> rows = jdbc.query("SELECT original_name,content_type,storage_key FROM feikong_attachment WHERE attachment_id=? AND organization_id=?",
                (rs, index) -> new AttachmentRow(rs.getString("original_name"), rs.getString("content_type"), rs.getString("storage_key")), id, actor.organizationId());
        if (rows.isEmpty()) throw ApiException.notFound("附件不存在");
        Path file = storageDirectory.resolve(rows.get(0).storageKey()).normalize();
        if (!file.startsWith(storageDirectory) || !Files.exists(file)) throw ApiException.notFound("附件文件不存在");
        String contentType = rows.get(0).contentType() == null ? MediaType.APPLICATION_OCTET_STREAM_VALUE : rows.get(0).contentType();
        return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + java.net.URLEncoder.encode(rows.get(0).name(), java.nio.charset.StandardCharsets.UTF_8))
                .contentType(MediaType.parseMediaType(contentType)).body(new FileSystemResource(file));
    }

    @PostMapping("/finance/invoices/verify")
    public ApiEnvelope<JsonNode> verifyInvoices(@RequestBody JsonNode body, HttpServletRequest request) {
        return ApiEnvelope.ok(finance.verifyInvoices(body, actors.current(request)));
    }

    @PostMapping("/finance/invoices/recognize")
    public ApiEnvelope<JsonNode> recognizeInvoice(@RequestBody JsonNode body, HttpServletRequest request) {
        actors.current(request);
        throw new ApiException(HttpStatus.NOT_IMPLEMENTED, "OCR 识票适配器尚未配置；接入发票识别服务后开放此接口");
    }

    private record AttachmentRow(String name, String contentType, String storageKey) { }
}
