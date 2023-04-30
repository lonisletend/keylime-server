package com.lonestack.keylime.mapper;

import com.lonestack.keylime.model.Plan;
import org.apache.ibatis.annotations.Param;

public interface PlanMapper {
    int insert(Plan plan);

    Plan getById(@Param("id") Long id);

    int updateById(Plan plan);

    int deleteById(@Param("id") Long id);
}
