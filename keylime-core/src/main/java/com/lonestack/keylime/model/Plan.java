package com.lonestack.keylime.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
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
    private Long dt;
    private Integer isDeleted;
}
