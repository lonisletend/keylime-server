package com.lonestack.keylime.service.impl;

import com.lonestack.keylime.builder.TaskBuilder;
import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.common.groups.*;
import com.lonestack.keylime.dto.TaskDto;
import com.lonestack.keylime.dto.TaskTransferRequest;
import com.lonestack.keylime.enums.ErrorEnum;
import com.lonestack.keylime.enums.TaskEnum;
import com.lonestack.keylime.mapper.CategoryMapper;
import com.lonestack.keylime.mapper.PlanMapper;
import com.lonestack.keylime.mapper.TaskMapper;
import com.lonestack.keylime.model.Category;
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
        TaskDto resultDto = BeanUtil.copy(task, TaskDto::new);
        if (task.getStatus() != null) {
            resultDto.setStatusName(TaskEnum.Status.getValueByKey(task.getStatus()));
        }
        if (task.getPlanId() != null) {
            Plan plan = planMapper.getById(task.getPlanId());
            if (plan != null
                    && !Integer.valueOf(1).equals(plan.getIsDeleted())
                    && taskDto.getUserId().equals(plan.getUserId())) {
                resultDto.setPlanTitle(plan.getTitle());
                resultDto.setCategoryId(plan.getCatId());
                if (plan.getCatId() != null) {
                    Category category = categoryMapper.getByIdAndUserId(plan.getCatId(), taskDto.getUserId());
                    if (category != null) {
                        resultDto.setCategoryName(category.getName());
                    }
                }
            }
        }
        return new Result<>(resultDto);
    }

    @Override
    @Transactional
    public Result<Void> transferTask(Long userId, TaskTransferRequest request) {
        BizAssert.satisfy(
                userId != null && request != null && request.getId() != null && request.getTargetPlanId() != null,
                ErrorEnum.ILLEGAL_ARGUMENT
        );

        Task task = taskMapper.getById(request.getId());
        BizAssert.satisfy(
                task != null && !Integer.valueOf(1).equals(task.getIsDeleted()) && userId.equals(task.getUserId()),
                ErrorEnum.TASK_NOT_EXIST
        );

        Plan targetPlan = planMapper.getById(request.getTargetPlanId());
        BizAssert.satisfy(
                targetPlan != null && !Integer.valueOf(1).equals(targetPlan.getIsDeleted()) && userId.equals(targetPlan.getUserId()),
                ErrorEnum.TASK_PLAN_NOT_EXIST
        );

        if (targetPlan.getId().equals(task.getPlanId())) {
            return Result.voidTrue();
        }

        try {
            int row = taskMapper.updatePlanId(task.getId(), userId, targetPlan.getId());
            BizAssert.satisfy(row == 1, ErrorEnum.TASK_UPDATE_FAILED);
        } catch (DuplicateKeyException e) {
            throw ErrorEnum.TASK_TRANSFER_TITLE_EXIST.bizException();
        }

        if (TaskEnum.Status.FINISHED.getKey().equals(task.getStatus())) {
            Plan sourcePlan = task.getPlanId() != null ? planMapper.getById(task.getPlanId()) : null;
            if (sourcePlan != null && sourcePlan.getComplNum() != null && sourcePlan.getComplNum() > 0) {
                int decRow = planMapper.completeDecrease(sourcePlan.getId(), sourcePlan.getComplNum());
                BizAssert.satisfy(decRow == 1, ErrorEnum.PLAN_UPDATE_FAILED);
            }
            int targetComplNum = targetPlan.getComplNum() != null ? targetPlan.getComplNum() : 0;
            int incRow = planMapper.completeIncrease(targetPlan.getId(), targetComplNum);
            BizAssert.satisfy(incRow == 1, ErrorEnum.PLAN_UPDATE_FAILED);
        }

        return Result.voidTrue();
    }
}
