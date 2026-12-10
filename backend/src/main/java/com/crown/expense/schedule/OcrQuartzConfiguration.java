/**
 * 发票 OCR 定时任务的 Quartz 配置。
 */
package com.crown.expense.schedule;

import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(prefix = "app.invoice.ocr.polling", name = "enabled", havingValue = "true")
public class OcrQuartzConfiguration {
    @Bean
    JobDetail invoiceOcrPollingJobDetail() {
        return JobBuilder.newJob(InvoiceOcrPollingJob.class)
                .withIdentity("invoiceOcrPollingJob", "invoice-ocr")
                .storeDurably()
                .build();
    }

    @Bean
    Trigger invoiceOcrPollingTrigger(JobDetail invoiceOcrPollingJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(invoiceOcrPollingJobDetail)
                .withIdentity("invoiceOcrPollingTrigger", "invoice-ocr")
                .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                        .withIntervalInSeconds(5)
                        .repeatForever())
                .build();
    }
}
