package org.example.lab_6.job;

import lombok.extern.slf4j.Slf4j;
import org.example.lab_6.service.OrderMaintenanceService;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobDataMap;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.quartz.QuartzJobBean;

@DisallowConcurrentExecution
@Slf4j
public class OrderReminderJob extends QuartzJobBean {

    public static final String KEY_CHANNEL = "channel";
    public static final String KEY_MAX_RETRIES = "maxRetries";

    @Autowired
    private OrderMaintenanceService orderMaintenanceService;

    @Override
    protected void executeInternal(JobExecutionContext context) throws JobExecutionException {
        JobDataMap mergedData = context.getMergedJobDataMap();

        if (!mergedData.containsKey(KEY_CHANNEL) || !mergedData.containsKey(KEY_MAX_RETRIES)) {
            throw new JobExecutionException("Missing required JobDataMap parameters: 'channel' or 'maxRetries'");
        }

        String channel = mergedData.getString(KEY_CHANNEL);
        int maxRetries = mergedData.getInt(KEY_MAX_RETRIES);

        if (channel == null || channel.isBlank() || maxRetries <= 0) {
            throw new JobExecutionException("Invalid JobDataMap parameters: channel=" + channel + ", maxRetries=" + maxRetries);
        }

        log.info("[JOB: OrderReminderJob] Triggered by '{}' with channel={}, maxRetries={}",
                context.getTrigger().getKey().getName(), channel, maxRetries);

        orderMaintenanceService.sendPendingPaymentReminders(channel, maxRetries);
    }
}