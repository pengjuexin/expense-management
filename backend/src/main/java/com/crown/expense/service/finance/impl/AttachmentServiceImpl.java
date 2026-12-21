/**
 * 业务服务实现：附件持久化与存储策略，通过 Mapper 访问数据。
 */
package com.crown.expense.service.finance.impl;


import com.crown.expense.common.Java8Compat;
import com.crown.expense.dao.finance.FinanceMapper;
import com.crown.expense.common.ApiException;
import com.crown.expense.security.Actor;
import com.crown.expense.service.finance.AttachmentService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Owns attachment persistence and storage policy; controllers only translate HTTP. */
@Service
public class AttachmentServiceImpl implements AttachmentService {
    private final FinanceMapper mapper;
    private final Path storageDirectory;

    public AttachmentServiceImpl(FinanceMapper mapper,
                                 @Value("${app.storage.local-directory:./data/attachments}") String storageDirectory) {
        this.mapper = mapper;
        this.storageDirectory = Paths.get(storageDirectory).toAbsolutePath().normalize();
    }

    /** 执行业务处理；关键参数：file、actor。 */
    @Override
    public Map<String, Object> upload(MultipartFile file, Actor actor) throws IOException {
        if (file.isEmpty()) throw ApiException.badRequest("请选择要上传的文件");
        String id = UUID.randomUUID().toString();
        String originalName = Paths.get(file.getOriginalFilename() == null ? "attachment" : file.getOriginalFilename()).getFileName().toString();
        String suffix = originalName.contains(".") ? originalName.substring(originalName.lastIndexOf('.')) : "";
        String storageKey = id + suffix;
        Files.createDirectories(storageDirectory);
        Path destination = storageDirectory.resolve(storageKey).normalize();
        if (!destination.startsWith(storageDirectory)) throw ApiException.badRequest("非法文件名");
        file.transferTo(destination);
        mapper.insertAttachment(id, actor.organizationId(), originalName, file.getContentType(), file.getSize(), storageKey, actor.id());
        return Java8Compat.mapOf("attachmentId", id, "id", id, "name", originalName, "size", file.getSize(),
                "type", file.getContentType() == null ? "application/octet-stream" : file.getContentType(), "url", "/api/attachments/" + id);
    }

    /** 执行业务处理；关键参数：id、actor。 */
    @Override
    public Download download(String id, Actor actor) {
        List<Map<String,Object>> rows = mapper.attachment(id, actor.organizationId());
        if (rows.isEmpty()) throw ApiException.notFound("附件不存在");
        Map<String,Object> attachment = rows.get(0);
        String key = (String) attachment.get("storageKey");
        Path file = storageDirectory.resolve(key).normalize();
        if (!file.startsWith(storageDirectory) || !Files.exists(file)) throw ApiException.notFound("附件文件不存在");
        String contentType = (String) attachment.get("contentType");
        return new Download(file, (String) attachment.get("name"), contentType == null ? "application/octet-stream" : contentType);
    }
}
