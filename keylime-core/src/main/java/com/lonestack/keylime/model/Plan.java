package com.lonestack.keylime.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class Plan {
    private Long id;
    private String title;
    private String description;
    private Integer type;
    private Long catId;
    private Integer priority;
    private Integer expNum;
    private Integer expDay;
    private Integer startTime;
    private Integer endTime;
    private Integer complNum;
    private Integer status;
    private Long userId;
    private Long ct;
    private Long ut;
    private Integer isDeleted;
}
