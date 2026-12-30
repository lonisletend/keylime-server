package com.lonestack.keylime.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

public final class RecurringTaskEnum {

    private RecurringTaskEnum() {
    }

    @Getter
    @AllArgsConstructor
    public enum RepeatType {
        DAILY(1, "每天"),
        WORKDAYS(2, "工作日"),
        WEEKLY(3, "每周"),
        MONTHLY(4, "每月"),
        YEARLY(5, "每年"),
        ;

        private final int key;
        private final String value;

        public static boolean isValid(Integer key) {
            if (key == null) return false;
            for (RepeatType type : values()) {
                if (type.key == key) return true;
            }
            return false;
        }
    }

    @Getter
    @AllArgsConstructor
    public enum CalendarType {
        SOLAR(0, "公历"),
        LUNAR(1, "农历"),
        ;

        private final int key;
        private final String value;

        public static boolean isValid(Integer key) {
            if (key == null) return false;
            for (CalendarType type : values()) {
                if (type.key == key) return true;
            }
            return false;
        }
    }

    @Getter
    @AllArgsConstructor
    public enum WorkdayMode {
        STANDARD(0, "仅周一至周五"),
        CN_LEGAL(1, "中国法定工作日（含调休）"),
        ;

        private final int key;
        private final String value;

        public static boolean isValid(Integer key) {
            if (key == null) return false;
            for (WorkdayMode mode : values()) {
                if (mode.key == key) return true;
            }
            return false;
        }
    }

    @Getter
    @AllArgsConstructor
    public enum GenerateCycle {
        DAILY(1, "按天"),
        WEEKLY(2, "按周"),
        MONTHLY(3, "按月"),
        YEARLY(4, "按年"),
        ;

        private final int key;
        private final String value;

        public static boolean isValid(Integer key) {
            if (key == null) return false;
            for (GenerateCycle cycle : values()) {
                if (cycle.key == key) return true;
            }
            return false;
        }
    }

    @Getter
    @AllArgsConstructor
    public enum Status {
        PAUSED(0, "已暂停"),
        ACTIVE(1, "启用中"),
        ;

        private final int key;
        private final String value;
    }
}
