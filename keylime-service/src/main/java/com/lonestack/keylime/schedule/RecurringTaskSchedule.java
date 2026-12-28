package com.lonestack.keylime.schedule;

import com.lonestack.keylime.service.RecurringTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

@Slf4j
@Component
@RequiredArgsConstructor
public class RecurringTaskSchedule {

    private final RecurringTaskService recurringTaskService;

    @Scheduled(cron = "${keylime.recurring.scan-cron:0 5 * * * ?}")
    public void scanAndGenerate() {
        runSafe("scheduled");
    }

    @EventListener(ApplicationReadyEvent.class)
    public void catchUpOnStartup() {
        CompletableFuture.runAsync(() -> runSafe("startup"));
    }

    private void runSafe(String trigger) {
        try {
            int count = recurringTaskService.generateAllActive();
            if (count > 0) {
                log.info("Recurring task {} scan generated {} task instances", trigger, count);
            }
        } catch (Exception e) {
            log.error("Recurring task {} scan failed", trigger, e);
        }
    }
}
