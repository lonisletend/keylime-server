package com.lonestack.keylime.service.impl;

import cn.hutool.core.date.ChineseDate;
import cn.hutool.core.date.chinese.LunarInfo;
import com.lonestack.keylime.enums.ErrorEnum;
import com.lonestack.keylime.enums.RecurringTaskEnum;
import com.lonestack.keylime.model.RecurringTask;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Month;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.regex.Pattern;

public final class RecurringTaskDateCalculator {

    public static final String DEFAULT_TIMEZONE = "Asia/Shanghai";
    private static final Pattern TIME_OF_DAY_PATTERN = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");
    private static final DateTimeFormatter FULL_DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private RecurringTaskDateCalculator() {
    }

    public static ZoneId resolveZone(String timezone) {
        if (timezone == null || timezone.trim().isEmpty()) {
            return ZoneId.of(DEFAULT_TIMEZONE);
        }
        try {
            return ZoneId.of(timezone.trim());
        } catch (Exception e) {
            return ZoneId.of(DEFAULT_TIMEZONE);
        }
    }

    public static String normalizeTimezone(String timezone) {
        if (timezone == null || timezone.trim().isEmpty()) {
            return DEFAULT_TIMEZONE;
        }
        try {
            return ZoneId.of(timezone.trim()).getId();
        } catch (Exception e) {
            throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException("时区不合法: " + timezone);
        }
    }

    public static int toDateInt(LocalDate date) {
        return date.getYear() * 10000 + date.getMonthValue() * 100 + date.getDayOfMonth();
    }

    public static LocalDate fromDateInt(int dateInt) {
        int year = dateInt / 10000;
        int month = (dateInt % 10000) / 100;
        int day = dateInt % 100;
        try {
            return LocalDate.of(year, month, day);
        } catch (Exception e) {
            throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException("日期格式不合法: " + dateInt);
        }
    }

    public static LocalDate computeWindowEnd(LocalDate today, int generateCycle) {
        if (generateCycle == RecurringTaskEnum.GenerateCycle.DAILY.getKey()) {
            return today;
        }
        if (generateCycle == RecurringTaskEnum.GenerateCycle.MONTHLY.getKey()) {
            return today.withDayOfMonth(today.lengthOfMonth());
        }
        if (generateCycle == RecurringTaskEnum.GenerateCycle.YEARLY.getKey()) {
            return today.withDayOfYear(today.lengthOfYear());
        }
        // 默认按周：覆盖至本周日
        return today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
    }

    public static String validateAndNormalizeRepeatDays(int repeatType, String repeatDays) {
        return validateAndNormalizeRepeatDays(repeatType, RecurringTaskEnum.CalendarType.SOLAR.getKey(), repeatDays);
    }

    public static String validateAndNormalizeRepeatDays(int repeatType, int calendarType, String repeatDays) {
        if (repeatType == RecurringTaskEnum.RepeatType.DAILY.getKey()
                || repeatType == RecurringTaskEnum.RepeatType.WORKDAYS.getKey()) {
            return "";
        }
        if (repeatDays == null || repeatDays.trim().isEmpty()) {
            throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException("请指定重复日期");
        }
        String[] parts = repeatDays.split(",");
        if (repeatType == RecurringTaskEnum.RepeatType.WEEKLY.getKey()) {
            TreeSet<Integer> days = new TreeSet<>();
            for (String raw : parts) {
                String token = raw.trim();
                if (token.isEmpty()) continue;
                int day;
                try {
                    day = Integer.parseInt(token);
                } catch (NumberFormatException e) {
                    throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException("周几参数不合法: " + token);
                }
                if (day < 1 || day > 7) {
                    throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException("周几范围应为 1~7");
                }
                days.add(day);
            }
            if (days.isEmpty()) {
                throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException("请至少选择一天");
            }
            StringBuilder sb = new StringBuilder();
            for (Integer d : days) {
                if (sb.length() > 0) sb.append(',');
                sb.append(d);
            }
            return sb.toString();
        }
        if (repeatType == RecurringTaskEnum.RepeatType.MONTHLY.getKey()) {
            boolean isLunar = calendarType == RecurringTaskEnum.CalendarType.LUNAR.getKey();
            int maxDay = isLunar ? 30 : 31;
            TreeSet<Integer> days = new TreeSet<>();
            boolean hasLast = false;
            for (String raw : parts) {
                String token = raw.trim().toUpperCase();
                if (token.isEmpty()) continue;
                if ("L".equals(token)) {
                    hasLast = true;
                    continue;
                }
                int day;
                try {
                    day = Integer.parseInt(token);
                } catch (NumberFormatException e) {
                    throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException("每月日期不合法: " + token);
                }
                if (day < 1 || day > maxDay) {
                    throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException(
                            isLunar ? "农历每月日期范围应为 1~30 或 L" : "每月日期范围应为 1~31 或 L");
                }
                days.add(day);
            }
            if (days.isEmpty() && !hasLast) {
                throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException("请至少选择一个日期");
            }
            StringBuilder sb = new StringBuilder();
            for (Integer d : days) {
                if (sb.length() > 0) sb.append(',');
                sb.append(d);
            }
            if (hasLast) {
                if (sb.length() > 0) sb.append(',');
                sb.append('L');
            }
            return sb.toString();
        }
        if (repeatType == RecurringTaskEnum.RepeatType.YEARLY.getKey()) {
            boolean isLunar = calendarType == RecurringTaskEnum.CalendarType.LUNAR.getKey();
            TreeSet<YearlyMonthDay> normalized = new TreeSet<>();
            for (String raw : parts) {
                String token = raw.trim().toUpperCase();
                if (token.isEmpty()) continue;
                String[] md = token.split("-");
                if (md.length != 2) {
                    throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException("每年日期格式应为 MM-DD 或 MM-L: " + token);
                }
                int month;
                try {
                    month = Integer.parseInt(md[0].trim());
                } catch (NumberFormatException e) {
                    throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException("月份不合法: " + token);
                }
                if (month < 1 || month > 12) {
                    throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException("月份范围应为 1~12");
                }
                String dayPart = md[1].trim();
                if ("L".equals(dayPart)) {
                    normalized.add(new YearlyMonthDay(month, 0, true));
                    continue;
                }
                int day;
                try {
                    day = Integer.parseInt(dayPart);
                } catch (NumberFormatException e) {
                    throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException("日期不合法: " + token);
                }
                int maxDay = isLunar ? 30 : Month.of(month).maxLength();
                if (day < 1 || day > maxDay) {
                    throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException(
                            isLunar
                                    ? "农历日期范围应为 1~30 或 L: " + token
                                    : month + "月日期范围应为 1~" + maxDay + ": " + token);
                }
                normalized.add(new YearlyMonthDay(month, day, false));
            }
            if (normalized.isEmpty()) {
                throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException("请至少选择一个年度日期");
            }
            StringBuilder sb = new StringBuilder();
            for (YearlyMonthDay item : normalized) {
                if (sb.length() > 0) sb.append(',');
                sb.append(item.format());
            }
            return sb.toString();
        }
        throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException("不支持的重复类型");
    }

    public static String validateTimeOfDay(String timeOfDay) {
        if (timeOfDay == null || timeOfDay.trim().isEmpty()) {
            return "";
        }
        String trimmed = timeOfDay.trim();
        if (!TIME_OF_DAY_PATTERN.matcher(trimmed).matches()) {
            throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException("时间格式应为 HH:mm");
        }
        return trimmed;
    }

    public static List<LocalDate> expandOccurrences(RecurringTask rule, LocalDate windowStart, LocalDate windowEnd) {
        return expandOccurrences(rule, windowStart, windowEnd, CnHolidayServiceImpl::lookupBuiltinOffDay);
    }

    public static List<LocalDate> expandOccurrences(RecurringTask rule,
                                                    LocalDate windowStart,
                                                    LocalDate windowEnd,
                                                    Function<LocalDate, Boolean> cnHolidayOffDayLookup) {
        if (rule == null || rule.getStartDate() == null || rule.getStartDate() <= 0) {
            return Collections.emptyList();
        }
        LocalDate ruleStart = fromDateInt(rule.getStartDate());
        LocalDate effectiveStart = windowStart.isAfter(ruleStart) ? windowStart : ruleStart;
        LocalDate effectiveEnd = windowEnd;
        if (rule.getEndDate() != null && rule.getEndDate() > 0) {
            LocalDate ruleEnd = fromDateInt(rule.getEndDate());
            if (ruleEnd.isBefore(effectiveEnd)) {
                effectiveEnd = ruleEnd;
            }
        }
        if (effectiveStart.isAfter(effectiveEnd)) {
            return Collections.emptyList();
        }

        int repeatType = rule.getRepeatType() != null ? rule.getRepeatType() : RecurringTaskEnum.RepeatType.DAILY.getKey();
        int interval = rule.getRepeatInterval() != null && rule.getRepeatInterval() > 0 ? rule.getRepeatInterval() : 1;
        int calendarType = rule.getCalendarType() != null ? rule.getCalendarType() : RecurringTaskEnum.CalendarType.SOLAR.getKey();
        boolean isLunar = calendarType == RecurringTaskEnum.CalendarType.LUNAR.getKey();
        int workdayMode = rule.getWorkdayMode() != null ? rule.getWorkdayMode() : RecurringTaskEnum.WorkdayMode.STANDARD.getKey();
        Function<LocalDate, Boolean> holidayLookup = cnHolidayOffDayLookup != null
                ? cnHolidayOffDayLookup
                : CnHolidayServiceImpl::lookupBuiltinOffDay;

        Set<Integer> weeklyDays = Collections.emptySet();
        Set<Integer> monthlyDays = Collections.emptySet();
        boolean monthlyLastDay = false;
        List<YearlyMonthDay> yearlyDates = Collections.emptyList();

        if (repeatType == RecurringTaskEnum.RepeatType.WEEKLY.getKey()) {
            weeklyDays = parseIntSet(rule.getRepeatDays());
            if (weeklyDays.isEmpty()) {
                return Collections.emptyList();
            }
        } else if (repeatType == RecurringTaskEnum.RepeatType.MONTHLY.getKey()) {
            monthlyDays = new HashSet<>();
            int maxDay = isLunar ? 30 : 31;
            if (rule.getRepeatDays() != null) {
                for (String token : rule.getRepeatDays().split(",")) {
                    String trimmed = token.trim().toUpperCase();
                    if ("L".equals(trimmed)) {
                        monthlyLastDay = true;
                    } else if (!trimmed.isEmpty()) {
                        try {
                            int d = Integer.parseInt(trimmed);
                            if (d >= 1 && d <= maxDay) {
                                monthlyDays.add(d);
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }
            if (monthlyDays.isEmpty() && !monthlyLastDay) {
                return Collections.emptyList();
            }
        } else if (repeatType == RecurringTaskEnum.RepeatType.YEARLY.getKey()) {
            yearlyDates = parseYearlyDates(rule.getRepeatDays(), isLunar);
            if (yearlyDates.isEmpty()) {
                return Collections.emptyList();
            }
        }

        LocalDate ruleStartMonday = ruleStart.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate ruleStartFirstOfMonth = ruleStart.withDayOfMonth(1);
        ChineseDate ruleStartLunar = isLunar
                && (repeatType == RecurringTaskEnum.RepeatType.MONTHLY.getKey()
                || repeatType == RecurringTaskEnum.RepeatType.YEARLY.getKey())
                ? new ChineseDate(ruleStart)
                : null;
        int ruleStartLunarMonthSerial = ruleStartLunar != null ? lunarMonthSerial(ruleStartLunar) : 0;
        int ruleStartLunarYear = ruleStartLunar != null ? ruleStartLunar.getChineseYear() : 0;

        List<LocalDate> result = new ArrayList<>();
        LocalDate cursor = effectiveStart;
        while (!cursor.isAfter(effectiveEnd)) {
            if (matchesDate(cursor, ruleStart, ruleStartMonday, ruleStartFirstOfMonth,
                    ruleStartLunarYear, ruleStartLunarMonthSerial,
                    repeatType, interval, isLunar, workdayMode, holidayLookup,
                    weeklyDays, monthlyDays, monthlyLastDay, yearlyDates)) {
                result.add(cursor);
            }
            cursor = cursor.plusDays(1);
        }
        return result;
    }

    private static boolean matchesDate(LocalDate date,
                                       LocalDate ruleStart,
                                       LocalDate ruleStartMonday,
                                       LocalDate ruleStartFirstOfMonth,
                                       int ruleStartLunarYear,
                                       int ruleStartLunarMonthSerial,
                                       int repeatType,
                                       int interval,
                                       boolean isLunar,
                                       int workdayMode,
                                       Function<LocalDate, Boolean> holidayLookup,
                                       Set<Integer> weeklyDays,
                                       Set<Integer> monthlyDays,
                                       boolean monthlyLastDay,
                                       List<YearlyMonthDay> yearlyDates) {
        if (repeatType == RecurringTaskEnum.RepeatType.DAILY.getKey()) {
            long daysBetween = ChronoUnit.DAYS.between(ruleStart, date);
            return daysBetween >= 0 && daysBetween % interval == 0;
        }
        if (repeatType == RecurringTaskEnum.RepeatType.WORKDAYS.getKey()) {
            if (workdayMode == RecurringTaskEnum.WorkdayMode.CN_LEGAL.getKey()) {
                Boolean offDay = holidayLookup.apply(date);
                if (offDay != null) {
                    return !offDay;
                }
            }
            DayOfWeek dow = date.getDayOfWeek();
            return dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY;
        }
        if (repeatType == RecurringTaskEnum.RepeatType.WEEKLY.getKey()) {
            LocalDate currMonday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            long weeksBetween = ChronoUnit.WEEKS.between(ruleStartMonday, currMonday);
            return weeksBetween >= 0 && weeksBetween % interval == 0 && weeklyDays.contains(date.getDayOfWeek().getValue());
        }
        if (repeatType == RecurringTaskEnum.RepeatType.MONTHLY.getKey()) {
            if (isLunar) {
                ChineseDate cd = new ChineseDate(date);
                int lunarMonthsBetween = lunarMonthSerial(cd) - ruleStartLunarMonthSerial;
                if (lunarMonthsBetween < 0 || lunarMonthsBetween % interval != 0) {
                    return false;
                }
                int monthDays = lunarMonthDays(cd);
                int lunarDay = cd.getDay();
                if (monthlyLastDay && lunarDay == monthDays) {
                    return true;
                }
                for (Integer targetDay : monthlyDays) {
                    if (lunarDay == Math.min(targetDay, monthDays)) {
                        return true;
                    }
                }
                return false;
            }
            long monthsBetween = ChronoUnit.MONTHS.between(ruleStartFirstOfMonth, date.withDayOfMonth(1));
            if (monthsBetween < 0 || monthsBetween % interval != 0) {
                return false;
            }
            int monthLen = date.lengthOfMonth();
            int dayOfMonth = date.getDayOfMonth();
            if (monthlyLastDay && dayOfMonth == monthLen) {
                return true;
            }
            for (Integer targetDay : monthlyDays) {
                if (dayOfMonth == Math.min(targetDay, monthLen)) {
                    return true;
                }
            }
            return false;
        }
        if (repeatType == RecurringTaskEnum.RepeatType.YEARLY.getKey()) {
            if (isLunar) {
                ChineseDate cd = new ChineseDate(date);
                // 闰月年按正历月触发，避免同一年重复提醒两次
                if (cd.isLeapMonth()) {
                    return false;
                }
                int lunarYear = cd.getChineseYear();
                int yearsBetween = lunarYear - ruleStartLunarYear;
                if (yearsBetween < 0 || yearsBetween % interval != 0) {
                    return false;
                }
                int lunarMonth = cd.getMonth();
                int lunarDay = cd.getDay();
                int monthDays = LunarInfo.monthDays(lunarYear, lunarMonth);
                for (YearlyMonthDay target : yearlyDates) {
                    if (target.month != lunarMonth) continue;
                    if (target.lastDay) {
                        if (lunarDay == monthDays) return true;
                    } else if (lunarDay == Math.min(target.day, monthDays)) {
                        return true;
                    }
                }
                return false;
            }
            int yearsBetween = date.getYear() - ruleStart.getYear();
            if (yearsBetween < 0 || yearsBetween % interval != 0) {
                return false;
            }
            int monthValue = date.getMonthValue();
            int dayOfMonth = date.getDayOfMonth();
            int monthLen = date.lengthOfMonth();
            for (YearlyMonthDay target : yearlyDates) {
                if (target.month != monthValue) continue;
                if (target.lastDay) {
                    if (dayOfMonth == monthLen) return true;
                } else if (dayOfMonth == Math.min(target.day, monthLen)) {
                    return true;
                }
            }
            return false;
        }
        return false;
    }

    static int normalizedLunarMonth(ChineseDate cd) {
        // Hutool 5.8.x 中闰月 getMonth() 返回 leapMonth + 1，需减 1 还原真实农历月份
        return cd.isLeapMonth() ? cd.getMonth() - 1 : cd.getMonth();
    }

    static int lunarMonthDays(ChineseDate cd) {
        int year = cd.getChineseYear();
        if (cd.isLeapMonth()) {
            return LunarInfo.leapDays(year);
        }
        return LunarInfo.monthDays(year, cd.getMonth());
    }

    static int lunarMonthSerial(ChineseDate cd) {
        int targetYear = cd.getChineseYear();
        int targetMonth = normalizedLunarMonth(cd);
        boolean targetLeap = cd.isLeapMonth();
        int total = 0;
        for (int y = LunarInfo.BASE_YEAR; y < targetYear; y++) {
            total += 12 + (LunarInfo.leapMonth(y) > 0 ? 1 : 0);
        }
        int leapMonth = LunarInfo.leapMonth(targetYear);
        total += (targetMonth - 1);
        if (leapMonth > 0 && (targetMonth > leapMonth || (targetMonth == leapMonth && targetLeap))) {
            total += 1;
        }
        return total;
    }

    private static Set<Integer> parseIntSet(String repeatDays) {
        if (repeatDays == null || repeatDays.trim().isEmpty()) {
            return Collections.emptySet();
        }
        Set<Integer> set = new HashSet<>();
        for (String token : repeatDays.split(",")) {
            String trimmed = token.trim();
            if (trimmed.isEmpty()) continue;
            try {
                int v = Integer.parseInt(trimmed);
                if (v >= 1 && v <= 7) {
                    set.add(v);
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return set;
    }

    private static List<YearlyMonthDay> parseYearlyDates(String repeatDays, boolean isLunar) {
        if (repeatDays == null || repeatDays.trim().isEmpty()) {
            return Collections.emptyList();
        }
        List<YearlyMonthDay> list = new ArrayList<>();
        for (String raw : repeatDays.split(",")) {
            String token = raw.trim().toUpperCase();
            if (token.isEmpty()) continue;
            String[] md = token.split("-");
            if (md.length != 2) continue;
            try {
                int month = Integer.parseInt(md[0].trim());
                if (month < 1 || month > 12) continue;
                String dayPart = md[1].trim();
                if ("L".equals(dayPart)) {
                    list.add(new YearlyMonthDay(month, 0, true));
                } else {
                    int day = Integer.parseInt(dayPart);
                    int maxDay = isLunar ? 30 : Month.of(month).maxLength();
                    if (day >= 1 && day <= maxDay) {
                        list.add(new YearlyMonthDay(month, day, false));
                    }
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return list;
    }

    public static String buildInstanceTitle(String baseTitle, LocalDate date) {
        String safeTitle = baseTitle == null ? "" : baseTitle.trim();
        return safeTitle + " (" + FULL_DATE_FMT.format(date) + ")";
    }

    public static String buildInstanceTitle(String baseTitle, LocalDate date, Long ruleId) {
        return buildInstanceTitle(baseTitle, date) + " #" + ruleId;
    }

    private record YearlyMonthDay(int month, int day, boolean lastDay) implements Comparable<YearlyMonthDay> {
        @Override
        public int compareTo(YearlyMonthDay other) {
            int cmp = Integer.compare(this.month, other.month);
            if (cmp != 0) return cmp;
            if (this.lastDay != other.lastDay) return this.lastDay ? 1 : -1;
            return Integer.compare(this.day, other.day);
        }

        String format() {
            String mm = String.format("%02d", month);
            return lastDay ? mm + "-L" : String.format("%s-%02d", mm, day);
        }
    }
}
