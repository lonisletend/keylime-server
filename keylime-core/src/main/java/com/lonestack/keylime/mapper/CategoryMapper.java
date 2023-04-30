package com.lonestack.keylime.mapper;

import com.lonestack.keylime.model.Category;
import org.apache.ibatis.annotations.Param;

public interface CategoryMapper {
    int insert(Category record);

    Category getById(@Param("id") Long id);

    int updateById(Category record);

    int deleteById(@Param("id") Long id);
}
