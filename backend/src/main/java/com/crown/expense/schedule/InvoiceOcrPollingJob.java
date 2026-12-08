/**
 * 发票 OCR 结果定时查询任务：每 5 秒处理已提交但未返回结果的识别任务。
 */
package com.crown.expense.schedule;

import com.crown.expense.service.invoice.InvoiceOcrTaskService;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@DisallowConcurrentExecution
public class InvoiceOcrPollingJob implements Job {
    private static final Logger log = LoggerFactory.getLogger(InvoiceOcrPollingJob.class);
    private final InvoiceOcrTaskService ocrTaskService;

    public InvoiceOcrPollingJob(InvoiceOcrTaskService ocrTaskService) {
        this.ocrTaskService = ocrTaskService;
    }

    @Override
    public void execute(JobExecutionContext context) {
        try {
            int completed = ocrTaskService.pollPending();
            if (completed > 0) log.info("发票 OCR 定时查询完成 {} 条", completed);
        } catch (RuntimeException exception) {
            // 单次查询失败不中断后续定时任务，下一轮继续处理待查询记录。
            log.error("发票 OCR 定时查询失败", exception);
        }
    }
}
