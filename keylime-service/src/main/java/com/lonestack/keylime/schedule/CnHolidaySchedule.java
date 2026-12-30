package com.lonestack.keylime.schedule;

import com.lonestack.keylime.service.CnHolidayService;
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
public class CnHolidaySchedule {

    private final CnHolidayService cnHolidayService;

    @Scheduled(cron = "${keylime.holiday.sync-cron:0 30 3 ? * SUN}")
    public void scheduledSync() {
        runSafe("scheduled");
    }

    @EventListener(ApplicationReadyEvent.class)
    public void syncOnStartup() {
        CompletableFuture.runAsync(() -> runSafe("startup"));
    }

    private void runSafe(String trigger) {
        try {
            cnHolidayService.syncUpcomingYears();
        } catch (Exception e) {
            log.warn("China holiday {} sync failed: {}", trigger, e.getMessage());
        }
    }
}
