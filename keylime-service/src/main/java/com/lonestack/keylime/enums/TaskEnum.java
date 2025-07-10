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
        SCHEDULING(2, "日程中"),
        FINISHED(5, "已完成"),
        ;

        private final Integer key;
        private final String value;

        // 静态Map用于快速查找状态名称
        private static final Map<Integer, String> STATUS_MAP = new HashMap<>();

        static {
            for (Status status : Status.values()) {
                STATUS_MAP.put(status.getKey(), status.getValue());
            }
        }

        /**
         * 根据状态key获取状态名称
         *
         * @param key 状态key
         * @return 状态名称
         */
        public static String getValueByKey(Integer key) {
            return STATUS_MAP.get(key);
        }

        public static Map<Integer, String> toMap() {
            Map<Integer, String> map = new HashMap<>();
            for (PlanEnum.Status status : PlanEnum.Status.values()) {
                map.put(status.getKey(), status.getValue());
            }
            return map;
        }
    }

}
