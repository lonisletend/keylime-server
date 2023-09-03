package com.lonestack.keylime.schedule;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.service.PlanService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class PlanAutoRefreshTask {

    private final PlanService planService;

//    @Scheduled(cron = "1 * * * * ?")
    @Scheduled(cron = "1 0 * * * ?")
    public void refresh() {
        log.info("Execute plan refresh task!");
        Result<Integer> result = planService.refreshAllPlan();
        if (!result.getStatus()) {
            log.error("Refresh plan list failed! {}", result.getMessage());
        } else {
            log.info("Refresh plan list success! update count: {}", result.getData());
        }
    }

}
