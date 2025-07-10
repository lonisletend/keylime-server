package com.lonestack.keylime.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Title: ScheduleTasDto.java <br>
 * Description: <br>
 *
 * @author yangxiaojia 2025-06-30
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScheduleTasDto {

    private Long id;

    private Long planId;

    private String planTitle;

    private Long taskId;

    private String taskTitle;

    private Long categoryId;

    private String categoryName;

    private Integer time;

    private Integer status;

}
