package com.lonestack.keylime.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecurringTask {
    private Long id;
    private Long userId;
    private Long planId;
    private String title;
    private String content;
    private Integer repeatType;
    private Integer repeatInterval;
    private String repeatDays;
    private Integer calendarType;
    private Integer workdayMode;
    private String scheduleTimeOfDay;
    private Integer remindEnabled;
    private Integer generateCycle;
    private String timezone;
    private Integer startDate;
    private Integer endDate;
    private Integer status;
    private Integer lastGeneratedDate;
    private Long ct;
    private Long ut;
    private Long dt;
    private Integer isDeleted;
}
