package com.lonestack.keylime.schedule;

import com.lonestack.keylime.config.WebPushProperties;
import com.lonestack.keylime.mapper.PlanMapper;
import com.lonestack.keylime.mapper.TaskMapper;
import com.lonestack.keylime.model.Plan;
import com.lonestack.keylime.model.Task;
import com.lonestack.keylime.push.WebPushClient;
import com.lonestack.keylime.service.PushSubscriptionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;

@Slf4j
@Component
public class TaskReminderTask {

    private static final int BATCH_LIMIT = 200;

    private final WebPushProperties properties;
    private final WebPushClient webPushClient;
    private final TaskMapper taskMapper;
    private final PlanMapper planMapper;
    private final PushSubscriptionService pushSubscriptionService;
    private final Executor webPushExecutor;

    public TaskReminderTask(
            WebPushProperties properties,
            WebPushClient webPushClient,
            TaskMapper taskMapper,
            PlanMapper planMapper,
            PushSubscriptionService pushSubscriptionService,
            @Qualifier("webPushExecutor") Executor webPushExecutor) {
        this.properties = properties;
        this.webPushClient = webPushClient;
        this.taskMapper = taskMapper;
        this.planMapper = planMapper;
        this.pushSubscriptionService = pushSubscriptionService;
        this.webPushExecutor = webPushExecutor;
    }

    @Scheduled(fixedDelayString = "${keylime.push.scan-interval-ms:30000}")
    public void scanAndDispatchReminders() {
        if (!webPushClient.isEnabled()) {
            return;
        }
        int now = (int) (System.currentTimeMillis() / 1000L);
        int windowStart = now - Math.max(1, properties.getGraceMinutes()) * 60;
        int windowEnd = now + Math.max(1, properties.getAdvanceMinutes()) * 60;

        List<Task> pendingTasks = taskMapper.listPendingReminders(windowStart, windowEnd, BATCH_LIMIT);
        if (pendingTasks == null || pendingTasks.isEmpty()) {
            return;
        }

        Map<Long, String> planTitleMap = loadPlanTitles(pendingTasks);
        for (Task task : pendingTasks) {
            if (taskMapper.markReminded(task.getId()) == 1) {
                String planTitle = planTitleMap.getOrDefault(task.getPlanId(), "");
                webPushExecutor.execute(() -> {
                    try {
                        pushSubscriptionService.sendTaskReminder(task, planTitle);
                    } catch (Exception e) {
                        log.error("Failed to dispatch push reminder for taskId={}", task.getId(), e);
                    }
                });
            }
        }
    }

    private Map<Long, String> loadPlanTitles(List<Task> tasks) {
        List<Long> planIds = tasks.stream()
                .map(Task::getPlanId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (planIds.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Plan> plans = planMapper.getListByIds(planIds);
        if (plans == null || plans.isEmpty()) {
            return Collections.emptyMap();
        }
        return plans.stream()
                .filter(p -> p.getId() != null && p.getTitle() != null)
                .collect(Collectors.toMap(Plan::getId, Plan::getTitle, (a, b) -> a));
    }
}
