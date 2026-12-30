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
    void computeWindowEnd_coversDailyWeeklyMonthlyYearly() {
        LocalDate wed = LocalDate.of(2026, 12, 30);
        assertEquals(wed, RecurringTaskDateCalculator.computeWindowEnd(wed, RecurringTaskEnum.GenerateCycle.DAILY.getKey()));
        assertEquals(LocalDate.of(2027, 1, 3), RecurringTaskDateCalculator.computeWindowEnd(wed, RecurringTaskEnum.GenerateCycle.WEEKLY.getKey()));
        assertEquals(LocalDate.of(2026, 12, 31), RecurringTaskDateCalculator.computeWindowEnd(wed, RecurringTaskEnum.GenerateCycle.MONTHLY.getKey()));
        assertEquals(LocalDate.of(2026, 12, 31), RecurringTaskDateCalculator.computeWindowEnd(LocalDate.of(2026, 3, 15), RecurringTaskEnum.GenerateCycle.YEARLY.getKey()));
    }

    @Test
    void expandOccurrences_standardWorkdaysSkipsWeekend() {
        RecurringTask rule = RecurringTask.builder()
                .repeatType(RecurringTaskEnum.RepeatType.WORKDAYS.getKey())
                .workdayMode(RecurringTaskEnum.WorkdayMode.STANDARD.getKey())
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
    void expandOccurrences_cnLegalWorkdaysRespectsHolidaysAndMakeupWeekends() {
        RecurringTask rule = RecurringTask.builder()
                .repeatType(RecurringTaskEnum.RepeatType.WORKDAYS.getKey())
                .workdayMode(RecurringTaskEnum.WorkdayMode.CN_LEGAL.getKey())
                .repeatInterval(1)
                .startDate(20261228)
                .endDate(0)
                .build();

        // 2027-01-01(周五) 元旦放假，应跳过
        List<LocalDate> newYearWeek = RecurringTaskDateCalculator.expandOccurrences(
                rule,
                LocalDate.of(2026, 12, 28),
                LocalDate.of(2027, 1, 3)
        );
        assertEquals(List.of(
                LocalDate.of(2026, 12, 28),
                LocalDate.of(2026, 12, 29),
                LocalDate.of(2026, 12, 30),
                LocalDate.of(2026, 12, 31)
        ), newYearWeek);

        // 2027-01-31(周日) 春节调休补班，应计入工作日；2027-02-05~13 春节放假跳过；2027-02-14(周日) 补班计入
        List<LocalDate> springFestivalRange = RecurringTaskDateCalculator.expandOccurrences(
                rule,
                LocalDate.of(2027, 1, 30),
                LocalDate.of(2027, 2, 15)
        );
        assertEquals(List.of(
                LocalDate.of(2027, 1, 31),
                LocalDate.of(2027, 2, 1),
                LocalDate.of(2027, 2, 2),
                LocalDate.of(2027, 2, 3),
                LocalDate.of(2027, 2, 4),
                LocalDate.of(2027, 2, 14),
                LocalDate.of(2027, 2, 15)
        ), springFestivalRange);
    }

    @Test
    void expandOccurrences_weeklyWithIntervalRespectsWeekParity() {
        RecurringTask rule = RecurringTask.builder()
                .repeatType(RecurringTaskEnum.RepeatType.WEEKLY.getKey())
                .repeatInterval(2)
                .repeatDays("1,3,5")
                .startDate(20261228)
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
                .calendarType(RecurringTaskEnum.CalendarType.SOLAR.getKey())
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
    void expandOccurrences_yearlySolarClampsFeb29InNonLeapYear() {
        RecurringTask rule = RecurringTask.builder()
                .repeatType(RecurringTaskEnum.RepeatType.YEARLY.getKey())
                .calendarType(RecurringTaskEnum.CalendarType.SOLAR.getKey())
                .repeatInterval(1)
                .repeatDays("02-29")
                .startDate(20240101)
                .endDate(0)
                .build();
        List<LocalDate> dates = RecurringTaskDateCalculator.expandOccurrences(
                rule,
                LocalDate.of(2024, 1, 1),
                LocalDate.of(2028, 12, 31)
        );
        assertEquals(List.of(
                LocalDate.of(2024, 2, 29),
                LocalDate.of(2025, 2, 28),
                LocalDate.of(2026, 2, 28),
                LocalDate.of(2027, 2, 28),
                LocalDate.of(2028, 2, 29)
        ), dates);
    }

    @Test
    void expandOccurrences_yearlyLunarSkipsLeapMonthAndClampsSmallMonth30() {
        // 2025 年存在闰六月（2025-07-25 为闰六月初一），农历六月初一应仅在正六月初一（2025-06-25）触发一次
        RecurringTask leapRule = RecurringTask.builder()
                .repeatType(RecurringTaskEnum.RepeatType.YEARLY.getKey())
                .calendarType(RecurringTaskEnum.CalendarType.LUNAR.getKey())
                .repeatInterval(1)
                .repeatDays("06-01")
                .startDate(20250101)
                .endDate(0)
                .build();
        List<LocalDate> juneDates = RecurringTaskDateCalculator.expandOccurrences(
                leapRule,
                LocalDate.of(2025, 6, 1),
                LocalDate.of(2025, 9, 1)
        );
        assertEquals(List.of(LocalDate.of(2025, 6, 25)), juneDates);

        // 农历腊月三十（12-30）遇小月（2024/2025 腊月均只有29天）自动在除夕廿九触发
        RecurringTask eveRule = RecurringTask.builder()
                .repeatType(RecurringTaskEnum.RepeatType.YEARLY.getKey())
                .calendarType(RecurringTaskEnum.CalendarType.LUNAR.getKey())
                .repeatInterval(1)
                .repeatDays("12-30")
                .startDate(20250101)
                .endDate(0)
                .build();
        List<LocalDate> eveDates = RecurringTaskDateCalculator.expandOccurrences(
                eveRule,
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2026, 3, 1)
        );
        assertEquals(List.of(
                LocalDate.of(2025, 1, 28), // 2024 腊月廿九
                LocalDate.of(2026, 2, 16)  // 2025 腊月廿九
        ), eveDates);
    }

    @Test
    void expandOccurrences_monthlyLunarMatchesFirstDayAcrossLeapMonth() {
        RecurringTask lunarMonthly = RecurringTask.builder()
                .repeatType(RecurringTaskEnum.RepeatType.MONTHLY.getKey())
                .calendarType(RecurringTaskEnum.CalendarType.LUNAR.getKey())
                .repeatInterval(1)
                .repeatDays("1")
                .startDate(20250601)
                .endDate(0)
                .build();
        List<LocalDate> dates = RecurringTaskDateCalculator.expandOccurrences(
                lunarMonthly,
                LocalDate.of(2025, 6, 20),
                LocalDate.of(2025, 9, 1)
        );
        // 六月初一、闰六月初一、七月初一
        assertEquals(List.of(
                LocalDate.of(2025, 6, 25),
                LocalDate.of(2025, 7, 25),
                LocalDate.of(2025, 8, 23)
        ), dates);
    }

    @Test
    void validateAndNormalizeRepeatDays_validatesWeeklyMonthlyYearlySolarAndLunar() {
        assertEquals("1,3,5", RecurringTaskDateCalculator.validateAndNormalizeRepeatDays(
                RecurringTaskEnum.RepeatType.WEEKLY.getKey(), "5, 1, 3, 1"));
        assertEquals("1,15,L", RecurringTaskDateCalculator.validateAndNormalizeRepeatDays(
                RecurringTaskEnum.RepeatType.MONTHLY.getKey(), "l, 15, 1, 15"));
        assertEquals("02-29,05-20", RecurringTaskDateCalculator.validateAndNormalizeRepeatDays(
                RecurringTaskEnum.RepeatType.YEARLY.getKey(), RecurringTaskEnum.CalendarType.SOLAR.getKey(), "5-20, 02-29, 5-20"));
        assertEquals("08-15,12-L", RecurringTaskDateCalculator.validateAndNormalizeRepeatDays(
                RecurringTaskEnum.RepeatType.YEARLY.getKey(), RecurringTaskEnum.CalendarType.LUNAR.getKey(), "12-l, 8-15"));

        assertThrows(BizException.class, () -> RecurringTaskDateCalculator.validateAndNormalizeRepeatDays(
                RecurringTaskEnum.RepeatType.WEEKLY.getKey(), "8"));
        assertThrows(BizException.class, () -> RecurringTaskDateCalculator.validateAndNormalizeRepeatDays(
                RecurringTaskEnum.RepeatType.MONTHLY.getKey(), RecurringTaskEnum.CalendarType.LUNAR.getKey(), "31"));
        assertThrows(BizException.class, () -> RecurringTaskDateCalculator.validateAndNormalizeRepeatDays(
                RecurringTaskEnum.RepeatType.YEARLY.getKey(), RecurringTaskEnum.CalendarType.SOLAR.getKey(), "02-30"));
        assertThrows(BizException.class, () -> RecurringTaskDateCalculator.validateAndNormalizeRepeatDays(
                RecurringTaskEnum.RepeatType.YEARLY.getKey(), RecurringTaskEnum.CalendarType.LUNAR.getKey(), "01-31"));
        assertThrows(BizException.class, () -> RecurringTaskDateCalculator.validateTimeOfDay("25:00"));
    }
}
