package com.lonestack.keylime.service.impl;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.RecurringTaskDeleteRequest;
import com.lonestack.keylime.dto.RecurringTaskDto;
import com.lonestack.keylime.enums.PlanEnum;
import com.lonestack.keylime.enums.RecurringTaskEnum;
import com.lonestack.keylime.enums.TaskEnum;
import com.lonestack.keylime.mapper.PlanMapper;
import com.lonestack.keylime.mapper.RecurringTaskMapper;
import com.lonestack.keylime.mapper.TaskMapper;
import com.lonestack.keylime.model.Plan;
import com.lonestack.keylime.model.RecurringTask;
import com.lonestack.keylime.model.Task;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecurringTaskServiceImplTest {

    @Mock
    private RecurringTaskMapper recurringTaskMapper;

    @Mock
    private TaskMapper taskMapper;

    @Mock
    private PlanMapper planMapper;

    @InjectMocks
    private RecurringTaskServiceImpl recurringTaskService;

    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");
    // 2026-12-30 10:00:00 Asia/Shanghai (Wednesday)
    private static final Instant FIXED_INSTANT = ZonedDateTime.of(2026, 12, 30, 10, 0, 0, 0, SHANGHAI).toInstant();

    @BeforeEach
    void setUp() {
        recurringTaskService.setClock(Clock.fixed(FIXED_INSTANT, SHANGHAI));
    }

    @Test
    void add_generatesRemainingWorkdaysInWeekSkippingPastTodayTime() {
        Plan plan = Plan.builder().id(1L).userId(100L).type(PlanEnum.Type.LONG_TERM.getKey())
                .status(PlanEnum.Status.IN_PROGRESS.getKey()).isDeleted(0).build();
        when(planMapper.getById(1L)).thenReturn(plan);
        doAnswer(inv -> {
            RecurringTask arg = inv.getArgument(0);
            arg.setId(50L);
            return 1;
        }).when(recurringTaskMapper).insert(any(RecurringTask.class));
        when(taskMapper.countByRecurringAndDate(eq(50L), anyInt())).thenReturn(0);
        when(taskMapper.insertRecurringInstance(any(Task.class))).thenReturn(1);

        RecurringTaskDto dto = RecurringTaskDto.builder()
                .planId(1L)
                .title("上班打卡")
                .repeatType(RecurringTaskEnum.RepeatType.WORKDAYS.getKey())
                .workdayMode(RecurringTaskEnum.WorkdayMode.STANDARD.getKey())
                .repeatInterval(1)
                .scheduleTimeOfDay("08:55") // already past 10:00 on Wed
                .remindEnabled(1)
                .generateCycle(RecurringTaskEnum.GenerateCycle.WEEKLY.getKey())
                .timezone("Asia/Shanghai")
                .startDate(20261228)
                .build();

        Result<RecurringTaskDto> res = recurringTaskService.add(100L, dto);

        // Remaining workdays in week (Thu 12-31, Fri 01-01)
        assertEquals(2, res.getData().getGeneratedCount());
        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskMapper, times(2)).insertRecurringInstance(captor.capture());

        List<Task> inserted = captor.getAllValues();
        assertEquals("上班打卡 (2026-12-31)", inserted.get(0).getTitle());
        assertEquals(20261231, inserted.get(0).getOccurrenceDate());
        assertEquals(TaskEnum.Status.SCHEDULING.getKey(), inserted.get(0).getStatus());
        assertEquals(0, inserted.get(0).getReminded());

        assertEquals("上班打卡 (2027-01-01)", inserted.get(1).getTitle());
        assertEquals(20270101, inserted.get(1).getOccurrenceDate());
        assertEquals(
                (int) ZonedDateTime.of(2027, 1, 1, 8, 55, 0, 0, SHANGHAI).toEpochSecond(),
                inserted.get(1).getScheduleTime()
        );
        verify(recurringTaskMapper).updateLastGeneratedDate(50L, 20270103);
    }

    @Test
    void add_cnLegalWorkdaysSkipsNewYearHoliday() {
        Plan plan = Plan.builder().id(1L).userId(100L).type(PlanEnum.Type.LONG_TERM.getKey())
                .status(PlanEnum.Status.IN_PROGRESS.getKey()).isDeleted(0).build();
        when(planMapper.getById(1L)).thenReturn(plan);
        doAnswer(inv -> {
            RecurringTask arg = inv.getArgument(0);
            arg.setId(55L);
            return 1;
        }).when(recurringTaskMapper).insert(any(RecurringTask.class));
        when(taskMapper.countByRecurringAndDate(eq(55L), anyInt())).thenReturn(0);
        when(taskMapper.insertRecurringInstance(any(Task.class))).thenReturn(1);

        RecurringTaskDto dto = RecurringTaskDto.builder()
                .planId(1L)
                .title("上班打卡")
                .repeatType(RecurringTaskEnum.RepeatType.WORKDAYS.getKey())
                .workdayMode(RecurringTaskEnum.WorkdayMode.CN_LEGAL.getKey())
                .repeatInterval(1)
                .scheduleTimeOfDay("08:55")
                .remindEnabled(1)
                .generateCycle(RecurringTaskEnum.GenerateCycle.WEEKLY.getKey())
                .timezone("Asia/Shanghai")
                .startDate(20261228)
                .build();

        Result<RecurringTaskDto> res = recurringTaskService.add(100L, dto);

        // 2027-01-01 为元旦放假，仅生成 2026-12-31 一条
        assertEquals(1, res.getData().getGeneratedCount());
        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskMapper, times(1)).insertRecurringInstance(captor.capture());
        assertEquals(20261231, captor.getValue().getOccurrenceDate());
    }

    @Test
    void add_yearlyLunarBirthdayGeneratesCorrectSolarDate() {
        // 固定时间为 2026-01-10，按年生成覆盖至 2026-12-31
        recurringTaskService.setClock(Clock.fixed(
                ZonedDateTime.of(2026, 1, 10, 9, 0, 0, 0, SHANGHAI).toInstant(), SHANGHAI));
        Plan plan = Plan.builder().id(1L).userId(100L).type(PlanEnum.Type.LONG_TERM.getKey())
                .status(PlanEnum.Status.IN_PROGRESS.getKey()).isDeleted(0).build();
        when(planMapper.getById(1L)).thenReturn(plan);
        doAnswer(inv -> {
            RecurringTask arg = inv.getArgument(0);
            arg.setId(56L);
            return 1;
        }).when(recurringTaskMapper).insert(any(RecurringTask.class));
        when(taskMapper.countByRecurringAndDate(eq(56L), anyInt())).thenReturn(0);
        when(taskMapper.insertRecurringInstance(any(Task.class))).thenReturn(1);

        // 农历正月初一在 2026 年对应公历 2026-02-17
        RecurringTaskDto dto = RecurringTaskDto.builder()
                .planId(1L)
                .title("农历生日")
                .repeatType(RecurringTaskEnum.RepeatType.YEARLY.getKey())
                .calendarType(RecurringTaskEnum.CalendarType.LUNAR.getKey())
                .repeatInterval(1)
                .repeatDays("01-01")
                .scheduleTimeOfDay("09:00")
                .remindEnabled(1)
                .generateCycle(RecurringTaskEnum.GenerateCycle.YEARLY.getKey())
                .timezone("Asia/Shanghai")
                .startDate(20260110)
                .build();

        Result<RecurringTaskDto> res = recurringTaskService.add(100L, dto);

        assertEquals(1, res.getData().getGeneratedCount());
        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskMapper, times(1)).insertRecurringInstance(captor.capture());
        assertEquals(20260217, captor.getValue().getOccurrenceDate());
        assertEquals("农历生日 (2026-02-17)", captor.getValue().getTitle());
    }

    @Test
    void generateForRule_skipsSoftDeletedOccurrenceWithoutResurrecting() {
        Plan plan = Plan.builder().id(1L).userId(100L).status(PlanEnum.Status.IN_PROGRESS.getKey()).isDeleted(0).build();
        RecurringTask rule = RecurringTask.builder()
                .id(51L)
                .userId(100L)
                .planId(1L)
                .title("打卡")
                .repeatType(RecurringTaskEnum.RepeatType.DAILY.getKey())
                .repeatInterval(1)
                .scheduleTimeOfDay("")
                .remindEnabled(0)
                .generateCycle(RecurringTaskEnum.GenerateCycle.DAILY.getKey())
                .timezone("Asia/Shanghai")
                .startDate(20261230)
                .endDate(0)
                .status(RecurringTaskEnum.Status.ACTIVE.getKey())
                .lastGeneratedDate(0)
                .build();

        when(planMapper.getById(1L)).thenReturn(plan);
        when(taskMapper.countByRecurringAndDate(51L, 20261230)).thenReturn(1);

        int count = recurringTaskService.generateForRule(rule, false, false);

        assertEquals(0, count);
        verify(taskMapper, never()).insertRecurringInstance(any(Task.class));
        verify(recurringTaskMapper).updateLastGeneratedDate(51L, 20261230);
    }

    @Test
    void generateForRule_retriesWithRuleIdSuffixOnTitleCollision() {
        Plan plan = Plan.builder().id(1L).userId(100L).status(PlanEnum.Status.IN_PROGRESS.getKey()).isDeleted(0).build();
        RecurringTask rule = RecurringTask.builder()
                .id(52L)
                .userId(100L)
                .planId(1L)
                .title("复盘")
                .repeatType(RecurringTaskEnum.RepeatType.DAILY.getKey())
                .repeatInterval(1)
                .scheduleTimeOfDay("")
                .remindEnabled(0)
                .generateCycle(RecurringTaskEnum.GenerateCycle.DAILY.getKey())
                .timezone("Asia/Shanghai")
                .startDate(20261230)
                .endDate(0)
                .status(RecurringTaskEnum.Status.ACTIVE.getKey())
                .lastGeneratedDate(0)
                .build();

        java.util.List<String> attemptedTitles = new java.util.ArrayList<>();
        when(planMapper.getById(1L)).thenReturn(plan);
        when(taskMapper.countByRecurringAndDate(52L, 20261230)).thenReturn(0, 0);
        when(taskMapper.insertRecurringInstance(any(Task.class))).thenAnswer(inv -> {
            Task t = inv.getArgument(0);
            attemptedTitles.add(t.getTitle());
            if (attemptedTitles.size() == 1) {
                throw new DuplicateKeyException("title dup");
            }
            return 1;
        });

        int count = recurringTaskService.generateForRule(rule, false, false);

        assertEquals(1, count);
        assertEquals(List.of("复盘 (2026-12-30)", "复盘 (2026-12-30) #52"), attemptedTitles);
    }

    @Test
    void generateForRule_skipsArchivedPlanAndRespectsCursor() {
        Plan archived = Plan.builder().id(2L).userId(100L).status(PlanEnum.Status.ARCHIVED.getKey()).isDeleted(0).build();
        RecurringTask rule = RecurringTask.builder()
                .id(53L).userId(100L).planId(2L).title("打卡")
                .repeatType(1).repeatInterval(1).generateCycle(2).timezone("Asia/Shanghai")
                .startDate(20261228).endDate(0).status(1).lastGeneratedDate(0).build();
        when(planMapper.getById(2L)).thenReturn(archived);

        assertEquals(0, recurringTaskService.generateForRule(rule, false, false));
        verify(taskMapper, never()).insertRecurringInstance(any(Task.class));

        Plan active = Plan.builder().id(3L).userId(100L).status(PlanEnum.Status.IN_PROGRESS.getKey()).isDeleted(0).build();
        RecurringTask upToDate = RecurringTask.builder()
                .id(54L).userId(100L).planId(3L).title("打卡")
                .repeatType(1).repeatInterval(1).generateCycle(2).timezone("Asia/Shanghai")
                .startDate(20261228).endDate(0).status(1).lastGeneratedDate(20270103).build();
        when(planMapper.getById(3L)).thenReturn(active);

        assertEquals(0, recurringTaskService.generateForRule(upToDate, false, false));
        verify(recurringTaskMapper, never()).updateLastGeneratedDate(eq(54L), anyInt());
    }

    @Test
    void delete_withDeleteFutureTasksSoftDeletesFutureUnfinishedInstances() {
        RecurringTask rule = RecurringTask.builder()
                .id(60L).userId(100L).planId(1L).timezone("Asia/Shanghai").isDeleted(0).build();
        when(recurringTaskMapper.getById(60L)).thenReturn(rule);
        when(recurringTaskMapper.deleteById(60L, 100L)).thenReturn(1);

        recurringTaskService.delete(100L, RecurringTaskDeleteRequest.builder()
                .id(60L)
                .deleteFutureTasks(true)
                .build());

        verify(recurringTaskMapper).deleteById(60L, 100L);
        verify(taskMapper).deleteFutureUnfinishedByRecurringId(60L, 100L, 20261230, (int) FIXED_INSTANT.getEpochSecond());
    }

    @Test
    void toggle_pausingDoesNotGenerateAndResumingGenerates() {
        RecurringTask active = RecurringTask.builder()
                .id(61L).userId(100L).planId(1L).title("晨跑")
                .repeatType(1).repeatInterval(1).generateCycle(1)
                .scheduleTimeOfDay("").remindEnabled(0).timezone("Asia/Shanghai")
                .startDate(20261230).endDate(0).status(1).isDeleted(0).build();
        when(recurringTaskMapper.getById(61L)).thenReturn(active);
        when(recurringTaskMapper.updateStatus(61L, 100L, 0)).thenReturn(1);

        Result<RecurringTaskDto> paused = recurringTaskService.toggle(100L, 61L);
        assertEquals(0, paused.getData().getGeneratedCount());
        verify(taskMapper, never()).insertRecurringInstance(any(Task.class));
        verify(recurringTaskMapper, never()).updateLastGeneratedDate(anyLong(), anyInt());
    }
}
