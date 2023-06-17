package com.lonestack.keylime.service;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.TaskDto;
import com.lonestack.keylime.dto.TaskGroupDto;

public interface TaskService {

    Result<Void> addTask(TaskDto taskDto);

    Result<Void> updateTask(TaskDto taskDto);

    Result<Void> deleteTask(TaskDto taskDto);

    Result<TaskGroupDto> getGroupTaskInfo(TaskDto taskDto);


}
