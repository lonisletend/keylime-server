package com.lonestack.keylime.service.impl;

import com.lonestack.keylime.builder.TaskBuilder;
import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.common.groups.*;
import com.lonestack.keylime.dto.TaskDto;
import com.lonestack.keylime.enums.ErrorEnum;
import com.lonestack.keylime.enums.TaskEnum;
import com.lonestack.keylime.mapper.CategoryMapper;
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

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TaskServiceImpl implements TaskService {

    private final TaskMapper taskMapper;

    private final PlanMapper planMapper;

    private final CategoryMapper categoryMapper;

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
    @Transactional
    public Result<Void> updateTask(TaskDto taskDto) {
        ValidateUtils.validate(taskDto, Update.class);
        Task task = taskMapper.getById(taskDto.getId());
        BizAssert.satisfy(task != null && taskDto.getUserId().equals(task.getUserId()), ErrorEnum.TASK_NOT_EXIST);
        try {
            Task updateTask = BeanUtil.copy(taskDto, Task::new);
            if (taskDto.getScheduleTime() != null && !taskDto.getScheduleTime().equals(task.getScheduleTime())) {
                updateTask.setReminded(0);
            }
            int row = taskMapper.updateById(updateTask);
            BizAssert.satisfy(row == 1, ErrorEnum.TASK_UPDATE_FAILED);
        } catch (DuplicateKeyException e) {
            throw ErrorEnum.TASK_TITLE_EXIST.bizException();
        }
        return Result.voidTrue();
    }

    @Override
    @Transactional
    public Result<Void> updateTaskStatus(TaskDto taskDto) {
        ValidateUtils.validate(taskDto, Done.class);
        Task task = taskMapper.getById(taskDto.getId());
        BizAssert.satisfy(task != null && taskDto.getUserId().equals(task.getUserId()), ErrorEnum.TASK_NOT_EXIST);
        Integer targetStatus = taskDto.getStatus();
        if (TaskEnum.Status.AWAIT.getKey().equals(targetStatus)
                && task.getScheduleTime() != null
                && task.getScheduleTime() > 0) {
            targetStatus = TaskEnum.Status.SCHEDULING.getKey();
            taskDto.setStatus(targetStatus);
        }
        if (!task.getStatus().equals(targetStatus)) {
            // 状态发生变化 更新计划
            Plan plan = planMapper.getById(task.getPlanId());
            boolean wasFinished = TaskEnum.Status.FINISHED.getKey().equals(task.getStatus());
            boolean toFinished = TaskEnum.Status.FINISHED.getKey().equals(targetStatus);
            if (!wasFinished && toFinished) {
                taskDto.setComplTime(System.currentTimeMillis());
                int row = planMapper.completeIncrease(plan.getId(), plan.getComplNum());
                BizAssert.satisfy(row == 1, ErrorEnum.PLAN_UPDATE_FAILED);
            } else if (wasFinished && !toFinished) {
                taskDto.setComplTime(0L);
                if (plan != null && plan.getComplNum() != null && plan.getComplNum() > 0) {
                    int row = planMapper.completeDecrease(plan.getId(), plan.getComplNum());
                    BizAssert.satisfy(row == 1, ErrorEnum.PLAN_UPDATE_FAILED);
                }
            }
            int row = taskMapper.updateById(BeanUtil.copy(taskDto, Task::new));
            BizAssert.satisfy(row == 1, ErrorEnum.TASK_UPDATE_FAILED);
        }
        return Result.voidTrue();
    }

    @Override
    @Transactional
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

        // 如果包含scheduleTime，计算当天的开始和结束时间戳
        if (taskDto.getScheduleTime() != null) {
            // scheduleTime是秒级凌晨时间戳，计算当天00:00:00和23:59:59的时间戳
            int dayStartTimestamp = taskDto.getScheduleTime();
            int dayEndTimestamp = dayStartTimestamp + 24 * 60 * 60 - 1; // 加上一天的秒数减1

            taskQuery.setStartScheduleTime(dayStartTimestamp);
            taskQuery.setEndScheduleTime(dayEndTimestamp);
        }

        List<Task> taskList = taskMapper.getList(taskQuery);

        // 根据查询条件决定排序方式
        if (taskDto.getScheduleTime() != null) {
            // 当传入scheduleTime参数时，按scheduleTime排序
            taskList.sort(Comparator.comparing(Task::getScheduleTime, Comparator.nullsLast(Integer::compareTo)));

            // 使用TaskBuilder补充计划和分类信息
            TaskBuilder taskBuilder = new TaskBuilder(planMapper, categoryMapper);
            return new Result<>(taskBuilder.buildTaskDtoListWithPlanAndCategory(taskList, taskDto.getUserId()));
        } else if (TaskEnum.Status.AWAIT.getKey().equals(taskDto.getStatus())) {
            taskList.sort(Comparator.comparingLong(Task::getCt));
        } else if (TaskEnum.Status.FINISHED.getKey().equals(taskDto.getStatus())) {
            taskList.sort(Comparator.comparingLong(Task::getComplTime).thenComparingLong(Task::getId));
        }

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
