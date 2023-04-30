package com.lonestack.keylime.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class Task {
    private Long id;
    private Long planId;
    private String title;
    private String content;
    private Long userId;
    private Integer status;
    private Long complTime;
    private Long ct;
    private Long ut;
    private Integer isDeleted;
}
