package com.lonestack.keylime.mapper;

import com.lonestack.keylime.model.Task;
import org.apache.ibatis.annotations.Param;

public interface TaskMapper {
    int insert(Task task);

    Task getById(@Param("id") Long id);

    int updateById(Task task);

    int deleteById(@Param("id") Long id);
}
