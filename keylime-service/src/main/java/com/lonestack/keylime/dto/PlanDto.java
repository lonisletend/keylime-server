package com.lonestack.keylime.dto;

import com.lonestack.keylime.common.groups.Delete;
import com.lonestack.keylime.common.groups.Insert;
import com.lonestack.keylime.common.groups.Query;
import com.lonestack.keylime.common.groups.Update;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlanDto {

    @NotNull(groups = {Update.class, Delete.class}, message = "计划Id不能为空!")
    private Long id;

    @NotBlank(groups = {Insert.class}, message = "计划名称不能为空!")
    private String title;

    @NotNull(groups = {Insert.class}, message = "计划描述不能为空!")
    private String description;

    private Integer type;

    @NotNull(groups = {Insert.class}, message = "分类Id不能为空!")
    private Long catId;

    @NotNull(groups = {Insert.class}, message = "优先级不能为空!")
    private Integer priority;

    @NotNull(groups = {Insert.class}, message = "预期任务数不能为空!")
    @Min(value = 1, groups = {Insert.class}, message = "预期任务数至少为1!")
    @Max(value = 1000, groups = {Insert.class}, message = "预期任务数最多为1000!")
    private Integer expNum;

//    @NotNull(groups = {Insert.class}, message = "预期天数不能为空!")
//    @Min(value = 1, groups = {Insert.class}, message = "预期天数至少为1!")
//    @Max(value = 1000, groups = {Insert.class}, message = "预期天数最多为1000!")
    private Integer expDay;

    @NotNull(groups = {Insert.class, Update.class}, message = "开始时间不能为空!")
    private Integer startTime;

    @NotNull(groups = {Insert.class, Update.class}, message = "结束时间不能为空!")
    private Integer endTime;

    private Integer complNum;

//    @NotNull(groups = {Insert.class}, message = "任务状态不能为空!")
    private Integer status;

    @NotNull(groups = {Query.class, Insert.class, Update.class, Delete.class}, message = "用户Id不能为空!")
    private Long userId;

    private Long ct;
    private Long ut;
    private Long dt;
    private Integer isDeleted;

}
