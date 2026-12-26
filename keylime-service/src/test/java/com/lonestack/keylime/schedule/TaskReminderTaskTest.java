package com.lonestack.keylime.schedule;

import com.lonestack.keylime.config.WebPushProperties;
import com.lonestack.keylime.mapper.PlanMapper;
import com.lonestack.keylime.mapper.TaskMapper;
import com.lonestack.keylime.model.Plan;
import com.lonestack.keylime.model.Task;
import com.lonestack.keylime.push.WebPushClient;
import com.lonestack.keylime.service.PushSubscriptionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.concurrent.Executor;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskReminderTaskTest {

    @Mock
    private WebPushClient webPushClient;

    @Mock
    private TaskMapper taskMapper;

    @Mock
    private PlanMapper planMapper;

    @Mock
    private PushSubscriptionService pushSubscriptionService;

    private final Executor directExecutor = Runnable::run;

    @Test
    void skipsQueryWhenPushDisabled() {
        when(webPushClient.isEnabled()).thenReturn(false);
        TaskReminderTask task = new TaskReminderTask(
                new WebPushProperties(),
                webPushClient,
                taskMapper,
                planMapper,
                pushSubscriptionService,
                directExecutor
        );

        task.scanAndDispatchReminders();

        verifyNoInteractions(taskMapper, planMapper, pushSubscriptionService);
    }

    @Test
    void dispatchesOnlyTasksClaimedByMarkReminded() {
        when(webPushClient.isEnabled()).thenReturn(true);

        Task claimed = Task.builder().id(1L).planId(10L).userId(100L).title("A").scheduleTime(1798272000).build();
        Task alreadyClaimed = Task.builder().id(2L).planId(10L).userId(100L).title("B").scheduleTime(1798272000).build();
        Plan plan = Plan.builder().id(10L).title("WorkFlow").build();

        when(taskMapper.listPendingReminders(anyInt(), anyInt(), anyInt())).thenReturn(List.of(claimed, alreadyClaimed));
        when(planMapper.getListByIds(anyList())).thenReturn(List.of(plan));
        when(taskMapper.markReminded(1L)).thenReturn(1);
        when(taskMapper.markReminded(2L)).thenReturn(0);

        TaskReminderTask reminderTask = new TaskReminderTask(
                new WebPushProperties(),
                webPushClient,
                taskMapper,
                planMapper,
                pushSubscriptionService,
                directExecutor
        );

        reminderTask.scanAndDispatchReminders();

        verify(pushSubscriptionService).sendTaskReminder(claimed, "WorkFlow");
        verify(pushSubscriptionService, never()).sendTaskReminder(alreadyClaimed, "WorkFlow");
    }
}
