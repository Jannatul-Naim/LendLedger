package com.lendledger.scheduler;

import com.lendledger.service.DueDateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Spring Scheduler jobs (enabled by {@code @EnableScheduling} in AsyncSchedulingConfig).
 * <ul>
 *   <li>Every night just after midnight: mark past-due records as OVERDUE.</li>
 *   <li>Every morning at 9: "due soon" reminders.</li>
 * </ul>
 * The times are cron expressions in application.properties
 * (format: second minute hour day month weekday).
 * <p>
 * Because a laptop is often off at midnight, both jobs also run once when the
 * application starts (app.scheduler.run-on-startup). Running them twice is safe:
 * overdue records are not touched again and reminders are sent once per day.
 */
@Component
public class DueDateScheduler {

    private static final Logger log = LoggerFactory.getLogger(DueDateScheduler.class);

    private final DueDateService dueDateService;
    private final Clock clock;
    private final boolean runOnStartup;

    public DueDateScheduler(DueDateService dueDateService, Clock clock,
                            @Value("${app.scheduler.run-on-startup:true}") boolean runOnStartup) {
        this.dueDateService = dueDateService;
        this.clock = clock;
        this.runOnStartup = runOnStartup;
    }

    @Scheduled(cron = "${app.scheduler.overdue-cron}")
    public void markOverdue() {
        int count = dueDateService.markOverdueRecords(LocalDate.now(clock));
        log.info("Overdue check: {} record(s) marked OVERDUE", count);
    }

    @Scheduled(cron = "${app.scheduler.reminder-cron}")
    public void sendReminders() {
        int count = dueDateService.sendDueSoonReminders(LocalDate.now(clock));
        log.info("Reminder check: {} due-soon reminder(s) sent", count);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void runOnceAtStartup() {
        if (!runOnStartup) return;
        try {
            markOverdue();
            sendReminders();
        } catch (RuntimeException e) {
            log.warn("Start-up due-date check failed: {}", e.getMessage());
        }
    }
}
