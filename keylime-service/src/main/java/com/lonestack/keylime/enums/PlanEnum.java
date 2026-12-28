package com.lonestack.keylime.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

public final class PlanEnum {

    @Getter
    @AllArgsConstructor
    public enum Type {
        DEFAULT(0, "默认"),
        LONG_TERM(1, "长期"),
        ;

        private final int key;
        private final String value;

        public static boolean isLongTerm(Integer type) {
            return type != null && type == LONG_TERM.getKey();
        }

        public static boolean isValid(Integer type) {
            return type != null && (type == DEFAULT.getKey() || type == LONG_TERM.getKey());
        }
    }

    @Getter
    @AllArgsConstructor
    public enum Status {
        INITIALIZED(0, "未开始"),
        IN_PROGRESS(5, "进行中"),
        PAUSED(10, "暂停中"),
        COMPLETED(15, "已完成"),
        OVERDUE(20, "已逾期"),
        ARCHIVED(50, "已归档")
        ;

        private final int key;
        private final String value;

        public static Map<Integer, String> toMap() {
            Map<Integer, String> map = new HashMap<>();
            for (Status status : Status.values()) {
                map.put(status.getKey(), status.getValue());
            }
            return map;
        }
    }

    @Getter
    @AllArgsConstructor
    public enum Priority {
        P0(0, "P0"),
        P1(1, "P1"),
        P2(2, "P2"),
        ;

        private final int key;
        private final String value;
    }

}
