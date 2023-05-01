package com.lonestack.keylime.model;

import com.lonestack.keylime.common.groups.Delete;
import com.lonestack.keylime.common.groups.Insert;
import com.lonestack.keylime.common.groups.Update;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;


@Data
@Builder
public class Category {

    @NotNull(groups = {Update.class, Delete.class}, message = "分类Id不能为空!")
    private Long id;

    @NotBlank(groups = {Insert.class, Update.class}, message = "分类名称不能为空!")
    private String name;

    @NotNull(groups = {Insert.class, Update.class, Delete.class}, message = "所属用户不能为空!")
    private Long userId;

    private Long ct;

    private Long ut;

    private Integer isDeleted;
}
