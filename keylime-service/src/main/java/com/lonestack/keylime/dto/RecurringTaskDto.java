package com.lonestack.keylime.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecurringTaskDto {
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
    private Integer generatedCount;
    private Long ct;
    private Long ut;
}
