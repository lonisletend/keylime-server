package com.lonestack.keylime.dto;

import com.lonestack.keylime.common.groups.Delete;
import com.lonestack.keylime.common.groups.Insert;
import com.lonestack.keylime.common.groups.Update;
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
public class CategoryDto {

    @NotNull(groups = {Update.class, Delete.class}, message = "分类Id不能为空!")
    private Long id;

    @NotBlank(groups = {Insert.class, Update.class}, message = "分类名称不能为空!")
    private String name;

    @NotNull(groups = {Insert.class, Update.class, Delete.class}, message = "所属用户不能为空!")
    private Long userId;

    private Long ct;

    private Long ut;

    private Integer isDeleted;

    private Integer planCount;

    private Long targetCatId;

}
