package com.lonestack.keylime.mapper;

import com.lonestack.keylime.model.Plan;
import com.lonestack.keylime.query.PlanQuery;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface PlanMapper {
    int insert(Plan plan);

    Plan getById(@Param("id") Long id);

    List<Plan> getList(PlanQuery query);

    List<Plan> getListByIds(@Param("ids") List<Long> ids);

    List<Plan> getRefreshList();

    int updateById(Plan plan);

    int deleteById(PlanQuery query);

    int completeIncrease(@Param("id") Long id, @Param("originComplNum") Integer originComplNum);

    int completeDecrease(@Param("id") Long id, @Param("originComplNum") Integer originComplNum);
}
