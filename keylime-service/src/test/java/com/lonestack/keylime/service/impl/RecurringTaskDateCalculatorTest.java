package com.lonestack.keylime.service.impl;

import com.lonestack.keylime.enums.RecurringTaskEnum;
import com.lonestack.keylime.exception.BizException;
import com.lonestack.keylime.model.RecurringTask;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RecurringTaskDateCalculatorTest {

    @Test
    void computeWindowEnd_coversDailyWeeklyMonthly() {
        LocalDate wed = LocalDate.of(2026, 12, 30);
        assertEquals(wed, RecurringTaskDateCalculator.computeWindowEnd(wed, RecurringTaskEnum.GenerateCycle.DAILY.getKey()));
        assertEquals(LocalDate.of(2027, 1, 3), RecurringTaskDateCalculator.computeWindowEnd(wed, RecurringTaskEnum.GenerateCycle.WEEKLY.getKey()));
        assertEquals(LocalDate.of(2026, 12, 31), RecurringTaskDateCalculator.computeWindowEnd(wed, RecurringTaskEnum.GenerateCycle.MONTHLY.getKey()));
    }

    @Test
    void expandOccurrences_workdaysSkipsWeekend() {
        RecurringTask rule = RecurringTask.builder()
                .repeatType(RecurringTaskEnum.RepeatType.WORKDAYS.getKey())
                .repeatInterval(1)
                .startDate(20261228)
                .endDate(0)
                .build();
        List<LocalDate> dates = RecurringTaskDateCalculator.expandOccurrences(
                rule,
                LocalDate.of(2026, 12, 28),
                LocalDate.of(2027, 1, 3)
        );
        assertEquals(List.of(
                LocalDate.of(2026, 12, 28),
                LocalDate.of(2026, 12, 29),
                LocalDate.of(2026, 12, 30),
                LocalDate.of(2026, 12, 31),
                LocalDate.of(2027, 1, 1)
        ), dates);
    }

    @Test
    void expandOccurrences_weeklyWithIntervalRespectsWeekParity() {
        RecurringTask rule = RecurringTask.builder()
                .repeatType(RecurringTaskEnum.RepeatType.WEEKLY.getKey())
                .repeatInterval(2)
                .repeatDays("1,3,5")
                .startDate(20261228) // Monday week 0
                .endDate(0)
                .build();
        List<LocalDate> dates = RecurringTaskDateCalculator.expandOccurrences(
                rule,
                LocalDate.of(2026, 12, 28),
                LocalDate.of(2027, 1, 17)
        );
        assertEquals(List.of(
                LocalDate.of(2026, 12, 28),
                LocalDate.of(2026, 12, 30),
                LocalDate.of(2027, 1, 1),
                LocalDate.of(2027, 1, 11),
                LocalDate.of(2027, 1, 13),
                LocalDate.of(2027, 1, 15)
        ), dates);
    }

    @Test
    void expandOccurrences_monthlyClampsDay31AndDeduplicatesLastDay() {
        RecurringTask rule = RecurringTask.builder()
                .repeatType(RecurringTaskEnum.RepeatType.MONTHLY.getKey())
                .repeatInterval(1)
                .repeatDays("31,L")
                .startDate(20270101)
                .endDate(0)
                .build();
        List<LocalDate> dates = RecurringTaskDateCalculator.expandOccurrences(
                rule,
                LocalDate.of(2027, 1, 1),
                LocalDate.of(2027, 4, 30)
        );
        assertEquals(List.of(
                LocalDate.of(2027, 1, 31),
                LocalDate.of(2027, 2, 28),
                LocalDate.of(2027, 3, 31),
                LocalDate.of(2027, 4, 30)
        ), dates);
    }

    @Test
    void validateAndNormalizeRepeatDays_rejectsInvalidInput() {
        assertEquals("1,3,5", RecurringTaskDateCalculator.validateAndNormalizeRepeatDays(
                RecurringTaskEnum.RepeatType.WEEKLY.getKey(), "5, 1, 3, 1"));
        assertEquals("1,15,L", RecurringTaskDateCalculator.validateAndNormalizeRepeatDays(
                RecurringTaskEnum.RepeatType.MONTHLY.getKey(), "l, 15, 1, 15"));
        assertThrows(BizException.class, () -> RecurringTaskDateCalculator.validateAndNormalizeRepeatDays(
                RecurringTaskEnum.RepeatType.WEEKLY.getKey(), "8"));
        assertThrows(BizException.class, () -> RecurringTaskDateCalculator.validateTimeOfDay("25:00"));
    }
}
