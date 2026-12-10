/**
 * 发票 OCR 识别任务数据访问接口，SQL 位于 XML 映射文件。
 */
package com.crown.expense.dao.invoice;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface InvoiceOcrTaskMapper {
    /** 登记或重置发票 OCR 识别任务。 */
    int upsertSubmitted(@Param("ocrTaskId") String ocrTaskId,
                        @Param("organizationId") String organizationId,
                        @Param("attachmentId") String attachmentId);

    /** 争取一次外部查询机会；未到 next_poll_at 或已被其他请求抢走时返回 0。 */
    int claimForQuery(@Param("ocrTaskId") String ocrTaskId,
                      @Param("organizationId") String organizationId,
                      @Param("delaySeconds") int delaySeconds);

    /** 记录查询失败并延长下次轮询时间。 */
    int markQueryError(@Param("ocrTaskId") String ocrTaskId,
                       @Param("message") String message,
                       @Param("delaySeconds") int delaySeconds);

    /** 保存识别结果并结束任务。 */
    int complete(@Param("ocrTaskId") String ocrTaskId,
                 @Param("status") String status,
                 @Param("resultJson") String resultJson,
                 @Param("message") String message);

    /** 按附件查询当前组织的 OCR 任务。 */
    List<Map<String, Object>> byAttachments(@Param("organizationId") String organizationId,
                                            @Param("attachmentIds") List<String> attachmentIds);
}
