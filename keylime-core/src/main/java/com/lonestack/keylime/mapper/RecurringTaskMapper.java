package com.lonestack.keylime.mapper;

import com.lonestack.keylime.model.RecurringTask;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface RecurringTaskMapper {

    int insert(RecurringTask recurringTask);

    RecurringTask getById(@Param("id") Long id);

    List<RecurringTask> listByUserAndPlan(@Param("userId") Long userId,
                                          @Param("planId") Long planId,
                                          @Param("status") Integer status);

    List<RecurringTask> listActiveRules(@Param("limit") int limit);

    int updateById(RecurringTask recurringTask);

    int updateStatus(@Param("id") Long id,
                     @Param("userId") Long userId,
                     @Param("status") Integer status);

    int updateLastGeneratedDate(@Param("id") Long id,
                                @Param("lastGeneratedDate") int lastGeneratedDate);

    int resetLastGeneratedDate(@Param("id") Long id,
                               @Param("userId") Long userId);

    int deleteById(@Param("id") Long id,
                   @Param("userId") Long userId);
}
