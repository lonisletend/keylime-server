package com.lonestack.keylime.mapper;

import com.lonestack.keylime.model.Task;
import com.lonestack.keylime.query.TaskQuery;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface TaskMapper {
    int insert(Task task);

    Task getById(@Param("id") Long id);

    List<Task> getList(TaskQuery taskQuery);

    int updateById(Task task);

    int deleteById(Task task);

    List<Task> listPendingReminders(@Param("windowStart") int windowStart,
                                    @Param("windowEnd") int windowEnd,
                                    @Param("limit") int limit);

    int markReminded(@Param("id") Long id);

    int updatePlanId(@Param("id") Long id, @Param("userId") Long userId, @Param("planId") Long planId);

    int insertRecurringInstance(Task task);

    int countByRecurringAndDate(@Param("recurringId") Long recurringId,
                                @Param("occurrenceDate") int occurrenceDate);

    int deleteFutureUnfinishedByRecurringId(@Param("recurringId") Long recurringId,
                                            @Param("userId") Long userId,
                                            @Param("fromOccurrenceDate") int fromOccurrenceDate,
                                            @Param("nowEpochSec") int nowEpochSec);
}
