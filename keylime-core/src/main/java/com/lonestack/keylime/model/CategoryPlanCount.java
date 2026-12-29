package com.lonestack.keylime.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategoryPlanCount {
    private Long catId;
    private Integer planCount;
}
