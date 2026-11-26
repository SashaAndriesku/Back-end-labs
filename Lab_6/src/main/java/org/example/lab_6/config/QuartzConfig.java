package org.example.lab_6.config;

import org.example.lab_6.job.OrderCleanupJob;
import org.example.lab_6.job.OrderReminderJob;
import org.quartz.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.TimeZone;

@Configuration
public class QuartzConfig {

    public static final String GROUP_ORDERS = "orders-group";

    @Value("${app.quartz.reminder.default-max-retries:3}")
    private int defaultMaxRetries;

    @Value("${app.quartz.reminder.cron:0/15 * * * * ?}")
    private String reminderCron;

    @Value("${app.quartz.reminder.zone:Europe/Kyiv}")
    private String reminderTimeZone;

    @Value("${app.quartz.cleanup.interval-seconds:30}")
    private int cleanupIntervalSeconds;

    @Value("${app.quartz.cleanup.retention-days:7}")
    private int defaultRetentionDays;

    @Bean
    public JobDetail orderReminderJobDetail() {
        return JobBuilder.newJob(OrderReminderJob.class)
                .withIdentity("orderReminderJob", GROUP_ORDERS)
                .withDescription("Sends payment reminders for pending orders")
                .usingJobData(OrderReminderJob.KEY_CHANNEL, "EMAIL_DEFAULT")
                .usingJobData(OrderReminderJob.KEY_MAX_RETRIES, defaultMaxRetries)
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger orderReminderCronTrigger(JobDetail orderReminderJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(orderReminderJobDetail)
                .withIdentity("orderReminderCronTrigger", GROUP_ORDERS)
                .withDescription("Regular cron trigger for payment reminders")
                .withSchedule(CronScheduleBuilder.cronSchedule(reminderCron)
                        .inTimeZone(TimeZone.getTimeZone(reminderTimeZone))
                        .withMisfireHandlingInstructionFireAndProceed())
                .build();
    }

    @Bean
    public Trigger orderReminderUrgentSimpleTrigger(JobDetail orderReminderJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(orderReminderJobDetail)
                .withIdentity("orderReminderUrgentTrigger", GROUP_ORDERS)
                .withDescription("Periodic urgent trigger overriding channel parameter")
                .usingJobData(OrderReminderJob.KEY_CHANNEL, "PRIORITY_PUSH")
                .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                        .withIntervalInSeconds(25)
                        .repeatForever()
                        .withMisfireHandlingInstructionFireNow())
                .build();
    }

    @Bean
    public JobDetail orderCleanupJobDetail() {
        return JobBuilder.newJob(OrderCleanupJob.class)
                .withIdentity("orderCleanupJob", GROUP_ORDERS)
                .withDescription("Archives old cancelled orders")
                .usingJobData(OrderCleanupJob.KEY_RETENTION_DAYS, defaultRetentionDays)
                .storeDurably()
                .build();
    }

    @Bean
    public Trigger orderCleanupTrigger(JobDetail orderCleanupJobDetail) {
        return TriggerBuilder.newTrigger()
                .forJob(orderCleanupJobDetail)
                .withIdentity("orderCleanupTrigger", GROUP_ORDERS)
                .withDescription("Periodic cleanup trigger")
                .withSchedule(SimpleScheduleBuilder.simpleSchedule()
                        .withIntervalInSeconds(cleanupIntervalSeconds)
                        .repeatForever()
                        .withMisfireHandlingInstructionNextWithRemainingCount())
                .build();
    }
}