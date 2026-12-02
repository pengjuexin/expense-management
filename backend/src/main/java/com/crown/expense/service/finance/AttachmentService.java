/**
 * 业务服务接口：定义附件上传与下载的业务操作契约，由 AttachmentServiceImpl 实现。
 */
package com.crown.expense.service.finance;

import com.crown.expense.security.Actor;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

public interface AttachmentService {
    /** 执行业务处理；关键参数：file、actor。 */
    Map<String, Object> upload(MultipartFile file, Actor actor) throws IOException;

    /** 执行业务处理；关键参数：id、actor。 */
    Download download(String id, Actor actor);

    /** 执行业务处理；关键参数：file、name、contentType。 */
    record Download(Path file, String name, String contentType) { }
}
