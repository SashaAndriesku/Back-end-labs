package org.example.lab_6.job;

import lombok.extern.slf4j.Slf4j;
import org.example.lab_6.service.OrderMaintenanceService;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.quartz.QuartzJobBean;

@Slf4j
public class OrderCleanupJob extends QuartzJobBean {

    public static final String KEY_RETENTION_DAYS = "retentionDays";
    public static final int DEFAULT_RETENTION_DAYS = 7;

    @Autowired
    private OrderMaintenanceService orderMaintenanceService;

    @Override
    protected void executeInternal(JobExecutionContext context) throws JobExecutionException {
        JobDataMap mergedData = context.getMergedJobDataMap();

        int retentionDays = mergedData.containsKey(KEY_RETENTION_DAYS)
                ? mergedData.getInt(KEY_RETENTION_DAYS)
                : DEFAULT_RETENTION_DAYS;

        if (retentionDays < 0) {
            throw new JobExecutionException("retentionDays cannot be negative: " + retentionDays);
        }

        log.info("[JOB: OrderCleanupJob] Triggered with retentionDays={}", retentionDays);

        orderMaintenanceService.archiveCancelledOrders(retentionDays);
    }
}