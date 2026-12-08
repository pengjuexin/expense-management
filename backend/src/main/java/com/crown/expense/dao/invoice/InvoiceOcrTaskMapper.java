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

    /** 读取已提交且尚未返回识别结果的任务。 */
    List<Map<String, Object>> pendingTasks(@Param("limit") int limit);

    /** 记录一次查询时间；查询后仍未返回结果时使用。 */
    int markQueried(@Param("ocrTaskId") String ocrTaskId);

    /** 保存识别结果并结束任务。 */
    int complete(@Param("ocrTaskId") String ocrTaskId,
                 @Param("status") String status,
                 @Param("resultJson") String resultJson,
                 @Param("message") String message);

    /** 按附件查询当前组织的 OCR 任务。 */
    List<Map<String, Object>> byAttachments(@Param("organizationId") String organizationId,
                                            @Param("attachmentIds") List<String> attachmentIds);
}
