package com.lonestack.keylime.mapper;

import com.lonestack.keylime.model.Category;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface CategoryMapper {
    int insert(Category record);

    Category getById(@Param("id") Long id);

    Category getByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);

    List<Category> getListByUserId(@Param("userId") Long userId);

    int updateByIdAndUserId(Category record);

    int deleteByIdAndUserId(Category record);
}
