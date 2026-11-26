package org.example.lab_6;

import org.example.lab_6.config.QuartzConfig;
import org.example.lab_6.entity.OrderEntity;
import org.example.lab_6.entity.OrderStatus;
import org.example.lab_6.job.OrderCleanupJob;
import org.example.lab_6.job.OrderReminderJob;
import org.example.lab_6.repository.OrderRepository;
import org.example.lab_6.service.OrderMaintenanceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.quartz.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.TimeZone;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
class Lab6QuartzApplicationTests {

    @Autowired
    private Scheduler scheduler;

    @Autowired
    private JobDetail orderReminderJobDetail;

    @Autowired
    private Trigger orderReminderCronTrigger;

    @Autowired
    private Trigger orderReminderUrgentSimpleTrigger;

    @Autowired
    private JobDetail orderCleanupJobDetail;

    @Autowired
    private Trigger orderCleanupTrigger;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderMaintenanceService orderMaintenanceService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private Environment environment;

    @BeforeEach
    void cleanDatabase() {
        orderRepository.deleteAll();
    }

    // Сценарій 1: Завдання (Jobs) та тригери оголошуються в одному місці
    @Test
    @DisplayName("1. Jobs and triggers are declared in @Configuration with explicit JobKey, name, and group")
    void shouldDeclareJobsAndTriggersWithProperKeysAndGroups() throws SchedulerException {
        assertThat(orderReminderJobDetail.getKey())
                .isEqualTo(JobKey.jobKey("orderReminderJob", QuartzConfig.GROUP_ORDERS));
        assertThat(orderCleanupJobDetail.getKey())
                .isEqualTo(JobKey.jobKey("orderCleanupJob", QuartzConfig.GROUP_ORDERS));

        assertThat(orderReminderCronTrigger.getKey())
                .isEqualTo(TriggerKey.triggerKey("orderReminderCronTrigger", QuartzConfig.GROUP_ORDERS));
        assertThat(orderReminderCronTrigger.getJobKey())
                .isEqualTo(orderReminderJobDetail.getKey());

        assertThat(orderReminderUrgentSimpleTrigger.getKey())
                .isEqualTo(TriggerKey.triggerKey("orderReminderUrgentTrigger", QuartzConfig.GROUP_ORDERS));
        assertThat(orderReminderUrgentSimpleTrigger.getJobKey())
                .isEqualTo(orderReminderJobDetail.getKey());

        assertThat(orderCleanupTrigger.getKey())
                .isEqualTo(TriggerKey.triggerKey("orderCleanupTrigger", QuartzConfig.GROUP_ORDERS));
        assertThat(orderCleanupTrigger.getJobKey())
                .isEqualTo(orderCleanupJobDetail.getKey());

        assertThat(scheduler.checkExists(orderReminderJobDetail.getKey())).isTrue();
        assertThat(scheduler.checkExists(orderCleanupJobDetail.getKey())).isTrue();
    }

    // Сценарій 2: Параметри тригера мають пріоритет над значеннями завдання за замовчуванням
    @Test
    @DisplayName("2. Trigger JobDataMap overrides default JobDetail values while keeping unspecified defaults")
    void shouldMergeJobDataMapWithTriggerTakingPrecedence() {
        JobDataMap merged = new JobDataMap();
        merged.putAll(orderReminderJobDetail.getJobDataMap());
        merged.putAll(orderReminderUrgentSimpleTrigger.getJobDataMap());

        assertThat(merged.getString(OrderReminderJob.KEY_CHANNEL)).isEqualTo("PRIORITY_PUSH");
        assertThat(merged.getInt(OrderReminderJob.KEY_MAX_RETRIES)).isEqualTo(3);
    }

    // Сценарій 3: Завдання (Jobs) є «легкими» (мінімалістичними)
    @Test
    @DisplayName("3. Job reads JobDataMap and delegates work to a single Spring service call")
    void shouldKeepJobThinAndDelegateToService() {
        OrderMaintenanceService mockService = mock(OrderMaintenanceService.class);
        OrderReminderJob job = new OrderReminderJob();
        ReflectionTestUtils.setField(job, "orderMaintenanceService", mockService);

        JobDataMap mergedData = new JobDataMap();
        mergedData.put(OrderReminderJob.KEY_CHANNEL, "SMS");
        mergedData.put(OrderReminderJob.KEY_MAX_RETRIES, 2);

        JobExecutionContext context = mock(JobExecutionContext.class, RETURNS_DEEP_STUBS);
        when(context.getTrigger().getKey()).thenReturn(TriggerKey.triggerKey("testTrigger", "testGroup"));
        when(context.getMergedJobDataMap()).thenReturn(mergedData);

        ReflectionTestUtils.invokeMethod(job, "executeInternal", context);

        verify(mockService, times(1)).sendPendingPaymentReminders("SMS", 2);
        verifyNoMoreInteractions(mockService);
    }

    // Сценарій 4: У разі невідповідності параметрів завдання виникає явна помилка (або дефолт)
    @Test
    @DisplayName("4. Missing or misspelled JobDataMap key throws explicit exception or uses documented default")
    void shouldFailOnMissingRequiredKeyAndUseDefaultOnOptionalKey() {
        OrderReminderJob reminderJob = new OrderReminderJob();
        JobDataMap invalidMap = new JobDataMap();
        invalidMap.put("chanel_typo", "EMAIL");

        JobExecutionContext invalidContext = mock(JobExecutionContext.class, RETURNS_DEEP_STUBS);
        when(invalidContext.getMergedJobDataMap()).thenReturn(invalidMap);

        assertThatThrownBy(() -> ReflectionTestUtils.invokeMethod(reminderJob, "executeInternal", invalidContext))
                .hasRootCauseInstanceOf(JobExecutionException.class)
                .hasRootCauseMessage("Missing required JobDataMap parameters: 'channel' or 'maxRetries'");

        OrderMaintenanceService mockService = mock(OrderMaintenanceService.class);
        OrderCleanupJob cleanupJob = new OrderCleanupJob();
        ReflectionTestUtils.setField(cleanupJob, "orderMaintenanceService", mockService);

        JobExecutionContext emptyCleanupContext = mock(JobExecutionContext.class, RETURNS_DEEP_STUBS);
        when(emptyCleanupContext.getMergedJobDataMap()).thenReturn(new JobDataMap());

        ReflectionTestUtils.invokeMethod(cleanupJob, "executeInternal", emptyCleanupContext);

        verify(mockService, times(1)).archiveCancelledOrders(OrderCleanupJob.DEFAULT_RETENTION_DAYS);
    }

    // Сценарій 5: Паралельне виконання заборонено, якщо воно може зашкодити
    @Test
    @DisplayName("5. Concurrent execution is disallowed via @DisallowConcurrentExecution")
    void shouldDisallowConcurrentExecutionForOrderReminderJob() {
        assertThat(orderReminderJobDetail.isConcurrentExecutionDisallowed()).isTrue();
        assertThat(OrderReminderJob.class.isAnnotationPresent(DisallowConcurrentExecution.class)).isTrue();
    }

    // Сценарій 6: Кожен тригер має власну визначену поведінку на випадок пропуску запуску (misfire)
    @Test
    @DisplayName("6. Every trigger defines an explicit misfire instruction")
    void shouldHaveExplicitMisfireInstructionsOnAllTriggers() {
        assertThat(orderReminderCronTrigger.getMisfireInstruction())
                .isEqualTo(CronTrigger.MISFIRE_INSTRUCTION_FIRE_ONCE_NOW);

        assertThat(orderReminderUrgentSimpleTrigger.getMisfireInstruction())
                .isEqualTo(SimpleTrigger.MISFIRE_INSTRUCTION_FIRE_NOW);

        assertThat(orderCleanupTrigger.getMisfireInstruction())
                .isEqualTo(SimpleTrigger.MISFIRE_INSTRUCTION_RESCHEDULE_NEXT_WITH_REMAINING_COUNT);
    }

    // Сценарій 7: Cron-тригери не залежать від часового поясу сервера
    @Test
    @DisplayName("7. CronTrigger defines an explicit TimeZone independent of server default")
    void shouldHaveExplicitTimeZoneOnCronTrigger() {
        assertThat(orderReminderCronTrigger).isInstanceOf(CronTrigger.class);
        CronTrigger cronTrigger = (CronTrigger) orderReminderCronTrigger;

        assertThat(cronTrigger.getTimeZone()).isNotNull();
        assertThat(cronTrigger.getTimeZone().getID()).isEqualTo("Europe/Kyiv");
        assertThat(TimeZone.getTimeZone("Unknown/Zone").getID()).isEqualTo("GMT");
    }

    // Сценарій 8: Повторний запуск завдання є безпечним (ідемпотентність)
    @Test
    @DisplayName("8. Re-running job logic twice on the same data is idempotent")
    void shouldBeIdempotentWhenExecutedTwiceInARow() {
        OrderEntity order = orderRepository.save(OrderEntity.builder()
                .orderNumber("ORD-IDEMP-1")
                .customerEmail("user@example.com")
                .status(OrderStatus.PENDING_PAYMENT)
                .reminderSent(false)
                .archived(false)
                .retryCount(0)
                .createdAt(LocalDateTime.now().minusHours(1))
                .build());

        int firstRunProcessed = orderMaintenanceService.sendPendingPaymentReminders("EMAIL", 3);
        int secondRunProcessed = orderMaintenanceService.sendPendingPaymentReminders("EMAIL", 3);

        OrderEntity updated = orderRepository.findById(order.getId()).orElseThrow();
        assertThat(firstRunProcessed).isEqualTo(1);
        assertThat(secondRunProcessed).isEqualTo(0);
        assertThat(updated.isReminderSent()).isTrue();
    }

    // Сценарій 9: Невдале виконання обробляється цілеспрямовано (обмеження спроб без нескінченного циклу)
    @Test
    @DisplayName("9. Failing execution increments retry count and stops after maxRetries")
    void shouldLimitRetriesAndMarkOrderFailedOnRepeatedErrors() {
        OrderEntity failingOrder = orderRepository.save(OrderEntity.builder()
                .orderNumber("ORD-FAIL-99")
                .customerEmail("fail-user@example.com")
                .status(OrderStatus.PENDING_PAYMENT)
                .reminderSent(false)
                .archived(false)
                .retryCount(0)
                .createdAt(LocalDateTime.now().minusHours(1))
                .build());

        for (int i = 0; i < 4; i++) {
            orderMaintenanceService.sendPendingPaymentReminders("EMAIL", 3);
        }

        OrderEntity result = orderRepository.findById(failingOrder.getId()).orElseThrow();
        assertThat(result.getRetryCount()).isEqualTo(3);
        assertThat(result.getStatus()).isEqualTo(OrderStatus.FAILED);
        assertThat(result.isReminderSent()).isFalse();
        assertThat(result.getLastError()).contains("SMTP server unavailable");
    }

    // Сценарій 10: Розклад зберігається в базі даних за допомогою Liquibase
    @Test
    @DisplayName("10. Quartz JDBC tables exist via Liquibase and initialize-schema is set to never")
    void shouldPersistScheduleInJdbcStoreViaLiquibase() {
        assertThat(environment.getProperty("spring.quartz.job-store-type")).isEqualTo("jdbc");
        assertThat(environment.getProperty("spring.quartz.jdbc.initialize-schema")).isEqualTo("never");

        Integer jobDetailsCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM QRTZ_JOB_DETAILS", Integer.class);
        Integer triggersCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM QRTZ_TRIGGERS", Integer.class);

        assertThat(jobDetailsCount).isGreaterThanOrEqualTo(2);
        assertThat(triggersCount).isGreaterThanOrEqualTo(3);
    }
}