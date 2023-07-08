package com.lonestack.keylime.dto;

import com.lonestack.keylime.common.groups.*;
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
public class TaskDto {

    @NotNull(groups = {Update.class, Delete.class, Primary.class, Done.class}, message = "任务Id不能为空!")
    private Long id;

    @NotNull(groups = {Insert.class, Query.class}, message = "计划Id不能为空!")
    private Long planId;

    @NotBlank(groups = {Insert.class, Update.class}, message = "任务名称不能为空!")
    private String title;

    @NotNull(groups = {Update.class}, message = "记录内容不能为空!")
    private String content;

    @NotNull(groups = {Insert.class, Update.class, Delete.class, Query.class, Primary.class}, message = "用户Id不能为空!")
    private Long userId;

    @NotNull(groups = {Done.class}, message = "任务状态不能为空!")
    private Integer status;
    private Long complTime;
    private Long ct;
    private Long ut;
    private Integer isDeleted;

}
