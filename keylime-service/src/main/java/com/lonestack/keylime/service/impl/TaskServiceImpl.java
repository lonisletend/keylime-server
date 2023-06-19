package com.lonestack.keylime.service.impl;

import com.lonestack.keylime.builder.TaskBuilder;
import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.common.groups.Insert;
import com.lonestack.keylime.common.groups.Primary;
import com.lonestack.keylime.common.groups.Query;
import com.lonestack.keylime.common.groups.Update;
import com.lonestack.keylime.dto.TaskDto;
import com.lonestack.keylime.enums.ErrorEnum;
import com.lonestack.keylime.enums.TaskEnum;
import com.lonestack.keylime.mapper.PlanMapper;
import com.lonestack.keylime.mapper.TaskMapper;
import com.lonestack.keylime.model.Plan;
import com.lonestack.keylime.model.Task;
import com.lonestack.keylime.query.TaskQuery;
import com.lonestack.keylime.service.TaskService;
import com.lonestack.keylime.tools.BeanUtil;
import com.lonestack.keylime.tools.BizAssert;
import com.lonestack.keylime.tools.ValidateUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private final TaskMapper taskMapper;

    private final PlanMapper planMapper;

    @Override
    @Transactional
    public Result<Void> addTask(TaskDto taskDto) {
        ValidateUtils.validate(taskDto, Insert.class);
        Plan plan = planMapper.getById(taskDto.getPlanId());
        BizAssert.satisfy(plan != null && taskDto.getUserId().equals(plan.getUserId()), ErrorEnum.TASK_PLAN_NOT_EXIST);
        try {
            taskMapper.insert(new TaskBuilder(taskDto).buildNewTask());
        } catch (DuplicateKeyException e) {
            throw ErrorEnum.TASK_TITLE_EXIST.bizException();
        }
        return Result.voidTrue();
    }

    @Override
    public Result<Void> updateTask(TaskDto taskDto) {
        ValidateUtils.validate(taskDto, Update.class);
        Task task = taskMapper.getById(taskDto.getId());
        BizAssert.satisfy(task != null && taskDto.getUserId().equals(task.getUserId()), ErrorEnum.TASK_NOT_EXIST);
        if (TaskEnum.Status.FINISHED.getKey().equals(taskDto.getStatus())) {
            taskDto.setComplTime(System.currentTimeMillis());
        }
        try {
            int row = taskMapper.updateById(BeanUtil.copy(taskDto, Task::new));
            BizAssert.satisfy(row == 1, ErrorEnum.TASK_UPDATE_FAILED);
        } catch (DuplicateKeyException e) {
            throw ErrorEnum.TASK_TITLE_EXIST.bizException();
        }
        return Result.voidTrue();
    }

    @Override
    public Result<Void> deleteTask(TaskDto taskDto) {
        Task task = taskMapper.getById(taskDto.getId());
        BizAssert.satisfy(task != null && taskDto.getUserId().equals(task.getUserId()), ErrorEnum.TASK_NOT_EXIST);
        int row = taskMapper.deleteById(BeanUtil.copy(taskDto, Task::new));
        BizAssert.satisfy(row == 1, ErrorEnum.TASK_DELETE_FAILED);
        return Result.voidTrue();
    }

    @Override
    public Result<List<TaskDto>> getPlanTaskList(TaskDto taskDto) {
        ValidateUtils.validate(taskDto, Query.class);
        TaskQuery taskQuery = BeanUtil.copy(taskDto, TaskQuery::new);
        List<Task> taskList = taskMapper.getList(taskQuery);
        return new Result<>(BeanUtil.copyList(taskList, TaskDto::new));
    }

    @Override
    public Result<TaskDto> getById(TaskDto taskDto) {
        ValidateUtils.validate(taskDto, Primary.class);
        Task task = taskMapper.getById(taskDto.getId());
        BizAssert.satisfy(task != null && taskDto.getUserId().equals(task.getUserId()), ErrorEnum.TASK_NOT_EXIST);
        return new Result<>(BeanUtil.copy(task, TaskDto::new));
    }
}
