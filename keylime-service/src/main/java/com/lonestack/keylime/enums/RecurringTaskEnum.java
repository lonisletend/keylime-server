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
    public enum GenerateCycle {
        DAILY(1, "按天"),
        WEEKLY(2, "按周"),
        MONTHLY(3, "按月"),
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
