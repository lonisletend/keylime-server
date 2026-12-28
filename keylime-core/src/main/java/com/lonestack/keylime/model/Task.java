package com.lonestack.keylime.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Task {
    private Long id;
    private Long planId;
    private Long recurringId;
    private Integer occurrenceDate;
    private String title;
    private String content;
    private Long userId;
    private Integer status;
    private Integer scheduleTime;
    private Integer reminded;
    private Long complTime;
    private Long ct;
    private Long ut;
    private Long dt;
    private Integer isDeleted;
}
