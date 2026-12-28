package com.lonestack.keylime.service.impl;

import com.lonestack.keylime.enums.ErrorEnum;
import com.lonestack.keylime.enums.RecurringTaskEnum;
import com.lonestack.keylime.model.RecurringTask;

import java.time.DayOfWeek;
import java.time.LocalDate;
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
import java.util.regex.Pattern;

public final class RecurringTaskDateCalculator {

    public static final String DEFAULT_TIMEZONE = "Asia/Shanghai";
    private static final Pattern TIME_OF_DAY_PATTERN = Pattern.compile("^([01]\\d|2[0-3]):[0-5]\\d$");
    private static final DateTimeFormatter SHORT_DATE_FMT = DateTimeFormatter.ofPattern("MM-dd");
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
        // 默认按周：覆盖至本周日
        return today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));
    }

    public static String validateAndNormalizeRepeatDays(int repeatType, String repeatDays) {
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
                if (day < 1 || day > 31) {
                    throw ErrorEnum.RECURRING_TASK_RULE_INVALID.bizException("每月日期范围应为 1~31 或 L");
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

        Set<Integer> weeklyDays = Collections.emptySet();
        Set<Integer> monthlyDays = Collections.emptySet();
        boolean monthlyLastDay = false;
        if (repeatType == RecurringTaskEnum.RepeatType.WEEKLY.getKey()) {
            weeklyDays = parseIntSet(rule.getRepeatDays());
            if (weeklyDays.isEmpty()) {
                return Collections.emptyList();
            }
        } else if (repeatType == RecurringTaskEnum.RepeatType.MONTHLY.getKey()) {
            monthlyDays = new HashSet<>();
            if (rule.getRepeatDays() != null) {
                for (String token : rule.getRepeatDays().split(",")) {
                    String trimmed = token.trim().toUpperCase();
                    if ("L".equals(trimmed)) {
                        monthlyLastDay = true;
                    } else if (!trimmed.isEmpty()) {
                        try {
                            int d = Integer.parseInt(trimmed);
                            if (d >= 1 && d <= 31) {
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
        }

        LocalDate ruleStartMonday = ruleStart.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate ruleStartFirstOfMonth = ruleStart.withDayOfMonth(1);

        List<LocalDate> result = new ArrayList<>();
        LocalDate cursor = effectiveStart;
        while (!cursor.isAfter(effectiveEnd)) {
            if (matchesDate(cursor, ruleStart, ruleStartMonday, ruleStartFirstOfMonth,
                    repeatType, interval, weeklyDays, monthlyDays, monthlyLastDay)) {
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
                                       int repeatType,
                                       int interval,
                                       Set<Integer> weeklyDays,
                                       Set<Integer> monthlyDays,
                                       boolean monthlyLastDay) {
        if (repeatType == RecurringTaskEnum.RepeatType.DAILY.getKey()) {
            long daysBetween = ChronoUnit.DAYS.between(ruleStart, date);
            return daysBetween >= 0 && daysBetween % interval == 0;
        }
        if (repeatType == RecurringTaskEnum.RepeatType.WORKDAYS.getKey()) {
            DayOfWeek dow = date.getDayOfWeek();
            return dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY;
        }
        if (repeatType == RecurringTaskEnum.RepeatType.WEEKLY.getKey()) {
            LocalDate currMonday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            long weeksBetween = ChronoUnit.WEEKS.between(ruleStartMonday, currMonday);
            return weeksBetween >= 0 && weeksBetween % interval == 0 && weeklyDays.contains(date.getDayOfWeek().getValue());
        }
        if (repeatType == RecurringTaskEnum.RepeatType.MONTHLY.getKey()) {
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
        return false;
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

    public static String buildInstanceTitle(String baseTitle, LocalDate date, boolean includeYear) {
        String safeTitle = baseTitle == null ? "" : baseTitle.trim();
        String suffix = includeYear ? FULL_DATE_FMT.format(date) : SHORT_DATE_FMT.format(date);
        return safeTitle + " (" + suffix + ")";
    }
}
