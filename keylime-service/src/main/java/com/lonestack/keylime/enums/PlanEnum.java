package com.lonestack.keylime.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

public final class PlanEnum {

    @Getter
    @AllArgsConstructor
    public enum Type {
        DEFAULT(0, "默认"),
        ;

        private final int key;
        private final String value;
    }

    @Getter
    @AllArgsConstructor
    public enum Status {
        INITIALIZED(0, "初始化"),
        IN_PROGRESS(5, "进行中"),
        PAUSED(10, "暂停中"),
        COMPLETED(15, "已完成"),
        OVERDUE(20, "已逾期"),
        ;

        private final int key;
        private final String value;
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
