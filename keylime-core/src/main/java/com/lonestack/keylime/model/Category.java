package com.lonestack.keylime.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Category {

    private Long id;

    private String name;

    private Long userId;

    private Long ct;

    private Long ut;

    private Integer isDeleted;

}
