package com.lonestack.keylime.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class Category {
    private Long id;
    private String name;
    private Long userId;
    private Long ct;
    private Long ut;
    private Integer isDeleted;
}
