package com.lonestack.keylime.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.HashMap;
import java.util.Map;

public class TaskEnum {

    @Getter
    @AllArgsConstructor
    public enum Status {
        AWAIT(0, "待完成"),
        FINISHED(5, "已完成"),
        ;

        private final Integer key;
        private final String value;

        public static Map<Integer, String> toMap() {
            Map<Integer, String> map = new HashMap<>();
            for (PlanEnum.Status status : PlanEnum.Status.values()) {
                map.put(status.getKey(), status.getValue());
            }
            return map;
        }
    }

}
