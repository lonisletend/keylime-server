package com.lonestack.keylime.service.impl;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.RecurringTaskDeleteRequest;
import com.lonestack.keylime.dto.RecurringTaskDto;
import com.lonestack.keylime.enums.ErrorEnum;
import com.lonestack.keylime.enums.PlanEnum;
import com.lonestack.keylime.enums.RecurringTaskEnum;
import com.lonestack.keylime.enums.TaskEnum;
import com.lonestack.keylime.mapper.PlanMapper;
import com.lonestack.keylime.mapper.RecurringTaskMapper;
import com.lonestack.keylime.mapper.TaskMapper;
import com.lonestack.keylime.model.Plan;
import com.lonestack.keylime.model.RecurringTask;
import com.lonestack.keylime.model.Task;
import com.lonestack.keylime.service.CnHolidayService;
import com.lonestack.keylime.service.RecurringTaskService;
import com.lonestack.keylime.tools.BeanUtil;
import com.lonestack.keylime.tools.BizAssert;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Function;

@Slf4j
@Service
public class RecurringTaskServiceImpl implements RecurringTaskService {

    private static final int ACTIVE_SCAN_LIMIT = 500;
    private static final int PAST_REMINDER_GRACE_SECONDS = 600;

    private final RecurringTaskMapper recurringTaskMapper;
    private final TaskMapper taskMapper;
    private final PlanMapper planMapper;
    private final CnHolidayService cnHolidayService;

    private Clock clock = Clock.systemUTC();

    @Autowired
    public RecurringTaskServiceImpl(RecurringTaskMapper recurringTaskMapper,
                                    TaskMapper taskMapper,
                                    PlanMapper planMapper,
                                    @Autowired(required = false) CnHolidayService cnHolidayService) {
        this.recurringTaskMapper = recurringTaskMapper;
        this.taskMapper = taskMapper;
        this.planMapper = planMapper;
        this.cnHolidayService = cnHolidayService;
    }

    void setClock(Clock clock) {
        this.clock = clock;
    }

    @Override
    public Result<List<RecurringTaskDto>> list(Long userId, Long planId, Integer status) {
        BizAssert.satisfy(userId != null, ErrorEnum.ILLEGAL_ARGUMENT);
        List<RecurringTask> list = recurringTaskMapper.listByUserAndPlan(userId, planId, status);
        return new Result<>(BeanUtil.copyList(list, RecurringTaskDto::new));
    }

    @Override
    public Result<RecurringTaskDto> add(Long userId, RecurringTaskDto dto) {
        BizAssert.satisfy(userId != null && dto != null && dto.getPlanId() != null, ErrorEnum.ILLEGAL_ARGUMENT);
        Plan plan = planMapper.getById(dto.getPlanId());
        BizAssert.satisfy(
                plan != null && !Integer.valueOf(1).equals(plan.getIsDeleted()) && userId.equals(plan.getUserId()),
                ErrorEnum.TASK_PLAN_NOT_EXIST
        );

        RecurringTask rule = buildValidatedRule(userId, dto, null);
        rule.setStatus(RecurringTaskEnum.Status.ACTIVE.getKey());
        rule.setLastGeneratedDate(0);
        recurringTaskMapper.insert(rule);

        int generated = generateForRule(rule, true, true);
        RecurringTask latest = recurringTaskMapper.getById(rule.getId());
        RecurringTaskDto resultDto = BeanUtil.copy(latest != null ? latest : rule, RecurringTaskDto::new);
        resultDto.setGeneratedCount(generated);
        return new Result<>(resultDto);
    }

    @Override
    public Result<RecurringTaskDto> update(Long userId, RecurringTaskDto dto) {
        BizAssert.satisfy(userId != null && dto != null && dto.getId() != null, ErrorEnum.ILLEGAL_ARGUMENT);
        RecurringTask existing = requireOwnedRule(userId, dto.getId());

        RecurringTask updated = buildValidatedRule(userId, dto, existing);
        updated.setId(existing.getId());
        updated.setPlanId(existing.getPlanId());
        updated.setStatus(existing.getStatus());

        int row = recurringTaskMapper.updateById(updated);
        BizAssert.satisfy(row == 1, ErrorEnum.RECURRING_TASK_UPDATE_FAILED);

        int generated = 0;
        if (Integer.valueOf(RecurringTaskEnum.Status.ACTIVE.getKey()).equals(existing.getStatus())) {
            recurringTaskMapper.resetLastGeneratedDate(existing.getId(), userId);
            updated.setLastGeneratedDate(0);
            generated = generateForRule(updated, true, true);
        }

        RecurringTask latest = recurringTaskMapper.getById(existing.getId());
        RecurringTaskDto resultDto = BeanUtil.copy(latest != null ? latest : updated, RecurringTaskDto::new);
        resultDto.setGeneratedCount(generated);
        return new Result<>(resultDto);
    }

    @Override
    public Result<RecurringTaskDto> toggle(Long userId, Long id) {
        BizAssert.satisfy(userId != null && id != null, ErrorEnum.ILLEGAL_ARGUMENT);
        RecurringTask existing = requireOwnedRule(userId, id);

        int nextStatus = Integer.valueOf(RecurringTaskEnum.Status.ACTIVE.getKey()).equals(existing.getStatus())
                ? RecurringTaskEnum.Status.PAUSED.getKey()
                : RecurringTaskEnum.Status.ACTIVE.getKey();
        int row = recurringTaskMapper.updateStatus(id, userId, nextStatus);
        BizAssert.satisfy(row == 1, ErrorEnum.RECURRING_TASK_UPDATE_FAILED);

        existing.setStatus(nextStatus);
        int generated = 0;
        if (nextStatus == RecurringTaskEnum.Status.ACTIVE.getKey()) {
            generated = generateForRule(existing, true, true);
        }

        RecurringTask latest = recurringTaskMapper.getById(id);
        RecurringTaskDto resultDto = BeanUtil.copy(latest != null ? latest : existing, RecurringTaskDto::new);
        resultDto.setGeneratedCount(generated);
        return new Result<>(resultDto);
    }

    @Override
    public Result<Void> delete(Long userId, RecurringTaskDeleteRequest request) {
        BizAssert.satisfy(userId != null && request != null && request.getId() != null, ErrorEnum.ILLEGAL_ARGUMENT);
        RecurringTask existing = requireOwnedRule(userId, request.getId());

        int row = recurringTaskMapper.deleteById(existing.getId(), userId);
        BizAssert.satisfy(row == 1, ErrorEnum.RECURRING_TASK_DELETE_FAILED);

        if (Boolean.TRUE.equals(request.getDeleteFutureTasks())) {
            ZoneId zone = RecurringTaskDateCalculator.resolveZone(existing.getTimezone());
            Instant now = clock.instant();
            LocalDate today = now.atZone(zone).toLocalDate();
            int nowEpochSec = (int) now.getEpochSecond();
            taskMapper.deleteFutureUnfinishedByRecurringId(
                    existing.getId(),
                    userId,
                    RecurringTaskDateCalculator.toDateInt(today),
                    nowEpochSec
            );
        }
        return Result.voidTrue();
    }

    @Override
    public Result<Integer> generateNow(Long userId, Long id) {
        BizAssert.satisfy(userId != null && id != null, ErrorEnum.ILLEGAL_ARGUMENT);
        RecurringTask existing = requireOwnedRule(userId, id);
        int generated = generateForRule(existing, true, true);
        return new Result<>(generated);
    }

    @Override
    public int generateAllActive() {
        List<RecurringTask> rules = recurringTaskMapper.listActiveRules(ACTIVE_SCAN_LIMIT);
        if (rules == null || rules.isEmpty()) {
            return 0;
        }
        int totalGenerated = 0;
        for (RecurringTask rule : rules) {
            try {
                totalGenerated += generateForRule(rule, false, false);
            } catch (Exception e) {
                log.error("Failed to generate recurring tasks for ruleId={}", rule.getId(), e);
            }
        }
        return totalGenerated;
    }

    int generateForRule(RecurringTask rule, boolean skipPastTodayTime, boolean ignoreCursor) {
        if (rule == null || rule.getId() == null || rule.getPlanId() == null) {
            return 0;
        }
        Plan plan = planMapper.getById(rule.getPlanId());
        if (plan == null
                || Integer.valueOf(1).equals(plan.getIsDeleted())
                || Integer.valueOf(PlanEnum.Status.ARCHIVED.getKey()).equals(plan.getStatus())) {
            return 0;
        }

        ZoneId zone = RecurringTaskDateCalculator.resolveZone(rule.getTimezone());
        Instant now = clock.instant();
        LocalDate today = now.atZone(zone).toLocalDate();
        int nowEpochSec = (int) now.getEpochSecond();

        int generateCycle = rule.getGenerateCycle() != null
                ? rule.getGenerateCycle()
                : RecurringTaskEnum.GenerateCycle.WEEKLY.getKey();
        LocalDate windowEnd = RecurringTaskDateCalculator.computeWindowEnd(today, generateCycle);
        int windowEndInt = RecurringTaskDateCalculator.toDateInt(windowEnd);

        int lastGenerated = rule.getLastGeneratedDate() != null ? rule.getLastGeneratedDate() : 0;
        if (!ignoreCursor && lastGenerated >= windowEndInt) {
            return 0;
        }

        Function<LocalDate, Boolean> holidayLookup = cnHolidayService != null
                ? cnHolidayService::getOffDayOverride
                : CnHolidayServiceImpl::lookupBuiltinOffDay;
        List<LocalDate> occurrences = RecurringTaskDateCalculator.expandOccurrences(rule, today, windowEnd, holidayLookup);
        String timeOfDay = rule.getScheduleTimeOfDay() != null ? rule.getScheduleTimeOfDay().trim() : "";
        boolean hasTime = !timeOfDay.isEmpty();
        LocalTime parsedTime = hasTime ? LocalTime.parse(timeOfDay) : null;
        boolean remindEnabled = !Integer.valueOf(0).equals(rule.getRemindEnabled());

        int generated = 0;
        for (LocalDate occDate : occurrences) {
            int occDateInt = RecurringTaskDateCalculator.toDateInt(occDate);
            int scheduleEpochSec = 0;
            int status = TaskEnum.Status.AWAIT.getKey();
            int reminded = 0;

            if (hasTime && parsedTime != null) {
                scheduleEpochSec = (int) occDate.atTime(parsedTime).atZone(zone).toEpochSecond();
                if (skipPastTodayTime && occDate.equals(today) && scheduleEpochSec < nowEpochSec) {
                    continue;
                }
                status = TaskEnum.Status.SCHEDULING.getKey();
                if (!remindEnabled || scheduleEpochSec < nowEpochSec - PAST_REMINDER_GRACE_SECONDS) {
                    reminded = 1;
                }
            }

            if (insertWithTitleFallback(rule, occDate, occDateInt, status, scheduleEpochSec, reminded)) {
                generated++;
            }
        }

        recurringTaskMapper.updateLastGeneratedDate(rule.getId(), windowEndInt);
        return generated;
    }

    private boolean insertWithTitleFallback(RecurringTask rule,
                                            LocalDate occDate,
                                            int occDateInt,
                                            int status,
                                            int scheduleEpochSec,
                                            int reminded) {
        if (taskMapper.countByRecurringAndDate(rule.getId(), occDateInt) > 0) {
            return false;
        }

        Task instance = Task.builder()
                .planId(rule.getPlanId())
                .recurringId(rule.getId())
                .occurrenceDate(occDateInt)
                .title(RecurringTaskDateCalculator.buildInstanceTitle(rule.getTitle(), occDate))
                .content(rule.getContent() != null ? rule.getContent() : "")
                .userId(rule.getUserId())
                .status(status)
                .scheduleTime(scheduleEpochSec)
                .reminded(reminded)
                .build();

        try {
            return taskMapper.insertRecurringInstance(instance) == 1;
        } catch (DuplicateKeyException firstDup) {
            if (taskMapper.countByRecurringAndDate(rule.getId(), occDateInt) > 0) {
                return false;
            }
            instance.setTitle(RecurringTaskDateCalculator.buildInstanceTitle(rule.getTitle(), occDate, rule.getId()));
            try {
                return taskMapper.insertRecurringInstance(instance) == 1;
            } catch (DuplicateKeyException secondDup) {
                log.warn("Skipped recurring task instance due to duplicate key: ruleId={}, date={}", rule.getId(), occDateInt);
                return false;
            }
        }
    }

    private RecurringTask requireOwnedRule(Long userId, Long id) {
        RecurringTask rule = recurringTaskMapper.getById(id);
        BizAssert.satisfy(
                rule != null && !Integer.valueOf(1).equals(rule.getIsDeleted()) && userId.equals(rule.getUserId()),
                ErrorEnum.RECURRING_TASK_NOT_EXIST
        );
        return rule;
    }

    private RecurringTask buildValidatedRule(Long userId, RecurringTaskDto dto, RecurringTask existing) {
        String title = dto.getTitle() != null ? dto.getTitle().trim() : "";
        BizAssert.satisfy(!title.isEmpty() && title.length() <= 128, ErrorEnum.RECURRING_TASK_RULE_INVALID, "标题不能为空且不超过128字");

        Integer repeatType = dto.getRepeatType();
        BizAssert.satisfy(RecurringTaskEnum.RepeatType.isValid(repeatType), ErrorEnum.RECURRING_TASK_RULE_INVALID, "重复周期不合法");

        int repeatInterval = dto.getRepeatInterval() != null ? dto.getRepeatInterval() : 1;
        BizAssert.satisfy(repeatInterval >= 1 && repeatInterval <= 365, ErrorEnum.RECURRING_TASK_RULE_INVALID, "周期步长范围应为 1~365");

        int calendarType = RecurringTaskEnum.CalendarType.SOLAR.getKey();
        if (repeatType == RecurringTaskEnum.RepeatType.MONTHLY.getKey()
                || repeatType == RecurringTaskEnum.RepeatType.YEARLY.getKey()) {
            Integer rawCal = dto.getCalendarType() != null
                    ? dto.getCalendarType()
                    : (existing != null && existing.getCalendarType() != null
                    ? existing.getCalendarType()
                    : RecurringTaskEnum.CalendarType.SOLAR.getKey());
            BizAssert.satisfy(RecurringTaskEnum.CalendarType.isValid(rawCal), ErrorEnum.RECURRING_TASK_RULE_INVALID, "历法类型不合法");
            calendarType = rawCal;
        }

        int workdayMode = RecurringTaskEnum.WorkdayMode.STANDARD.getKey();
        if (repeatType == RecurringTaskEnum.RepeatType.WORKDAYS.getKey()) {
            Integer rawMode = dto.getWorkdayMode() != null
                    ? dto.getWorkdayMode()
                    : (existing != null && existing.getWorkdayMode() != null
                    ? existing.getWorkdayMode()
                    : RecurringTaskEnum.WorkdayMode.CN_LEGAL.getKey());
            BizAssert.satisfy(RecurringTaskEnum.WorkdayMode.isValid(rawMode), ErrorEnum.RECURRING_TASK_RULE_INVALID, "工作日模式不合法");
            workdayMode = rawMode;
        }

        String repeatDays = RecurringTaskDateCalculator.validateAndNormalizeRepeatDays(repeatType, calendarType, dto.getRepeatDays());
        String timeOfDay = RecurringTaskDateCalculator.validateTimeOfDay(dto.getScheduleTimeOfDay());

        int generateCycle = dto.getGenerateCycle() != null
                ? dto.getGenerateCycle()
                : RecurringTaskEnum.GenerateCycle.WEEKLY.getKey();
        BizAssert.satisfy(RecurringTaskEnum.GenerateCycle.isValid(generateCycle), ErrorEnum.RECURRING_TASK_RULE_INVALID, "创建周期不合法");

        String timezone = dto.getTimezone() != null && !dto.getTimezone().trim().isEmpty()
                ? RecurringTaskDateCalculator.normalizeTimezone(dto.getTimezone())
                : (existing != null ? RecurringTaskDateCalculator.normalizeTimezone(existing.getTimezone()) : RecurringTaskDateCalculator.DEFAULT_TIMEZONE);
        ZoneId zone = RecurringTaskDateCalculator.resolveZone(timezone);

        int startDate;
        if (dto.getStartDate() != null && dto.getStartDate() > 0) {
            RecurringTaskDateCalculator.fromDateInt(dto.getStartDate());
            startDate = dto.getStartDate();
        } else if (existing != null && existing.getStartDate() != null && existing.getStartDate() > 0) {
            startDate = existing.getStartDate();
        } else {
            startDate = RecurringTaskDateCalculator.toDateInt(clock.instant().atZone(zone).toLocalDate());
        }

        int endDate = 0;
        if (dto.getEndDate() != null && dto.getEndDate() > 0) {
            RecurringTaskDateCalculator.fromDateInt(dto.getEndDate());
            BizAssert.satisfy(dto.getEndDate() >= startDate, ErrorEnum.RECURRING_TASK_RULE_INVALID, "结束日期不能早于开始日期");
            endDate = dto.getEndDate();
        }

        int remindEnabled = dto.getRemindEnabled() != null && dto.getRemindEnabled() == 0 ? 0 : 1;
        String content = dto.getContent() != null ? dto.getContent() : "";

        return RecurringTask.builder()
                .userId(userId)
                .planId(existing != null ? existing.getPlanId() : dto.getPlanId())
                .title(title)
                .content(content)
                .repeatType(repeatType)
                .repeatInterval(repeatInterval)
                .repeatDays(repeatDays)
                .calendarType(calendarType)
                .workdayMode(workdayMode)
                .scheduleTimeOfDay(timeOfDay)
                .remindEnabled(remindEnabled)
                .generateCycle(generateCycle)
                .timezone(timezone)
                .startDate(startDate)
                .endDate(endDate)
                .build();
    }
}
