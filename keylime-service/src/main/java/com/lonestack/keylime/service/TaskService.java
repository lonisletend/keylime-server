package com.lonestack.keylime.service;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.TaskDto;
import com.lonestack.keylime.dto.TaskTransferRequest;

import java.util.List;

public interface TaskService {

    Result<Void> addTask(TaskDto taskDto);

    Result<Void> updateTask(TaskDto taskDto);

    Result<Void> updateTaskStatus(TaskDto taskDto);

    Result<Void> deleteTask(TaskDto taskDto);

    Result<List<TaskDto>> getPlanTaskList(TaskDto taskDto);

    Result<TaskDto> getById(TaskDto taskDto);

    Result<Void> transferTask(Long userId, TaskTransferRequest request);

}
