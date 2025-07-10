package com.lonestack.keylime.builder;

import com.lonestack.keylime.dto.TaskDto;
import com.lonestack.keylime.enums.TaskEnum;
import com.lonestack.keylime.mapper.CategoryMapper;
import com.lonestack.keylime.mapper.PlanMapper;
import com.lonestack.keylime.model.Category;
import com.lonestack.keylime.model.Plan;
import com.lonestack.keylime.model.Task;
import com.lonestack.keylime.tools.BeanUtil;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

public class TaskBuilder {

    private final TaskDto taskDto;
    private final PlanMapper planMapper;
    private final CategoryMapper categoryMapper;

    public TaskBuilder(TaskDto taskDto) {
        this.taskDto = taskDto;
        this.planMapper = null;
        this.categoryMapper = null;
    }

    public TaskBuilder(PlanMapper planMapper, CategoryMapper categoryMapper) {
        this.taskDto = null;
        this.planMapper = planMapper;
        this.categoryMapper = categoryMapper;
    }

    public Task buildNewTask() {
        Task task = BeanUtil.copy(taskDto, Task::new);
        if (Objects.isNull(task.getContent())) {
            task.setContent("");
        }
        task.setStatus(TaskEnum.Status.AWAIT.getKey());
        task.setComplTime(0L);
        return task;
    }

    public List<TaskDto> buildTaskDtoListWithPlanAndCategory(List<Task> taskList, Long userId) {
        if (taskList == null || taskList.isEmpty()) {
            return new ArrayList<>();
        }

        // 获取所有不重复的planId
        List<Long> planIds = taskList.stream()
                .map(Task::getPlanId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());

        // 批量查询计划信息
        Map<Long, Plan> planMap = new HashMap<>();
        if (!planIds.isEmpty()) {
            List<Plan> plans = planMapper.getListByIds(planIds);
            planMap = plans.stream()
                    .collect(Collectors.toMap(Plan::getId, Function.identity()));
        }

        // 查询用户的所有分类信息
        List<Category> categories = categoryMapper.getListByUserId(userId);
        Map<Long, Category> categoryMap = categories.stream()
                .collect(Collectors.toMap(Category::getId, Function.identity()));

        // 组装TaskDto列表
        List<TaskDto> taskDtoList = new ArrayList<>();
        for (Task task : taskList) {
            TaskDto taskDto = BeanUtil.copy(task, TaskDto::new);

            // 补充状态名称
            if (task.getStatus() != null) {
                taskDto.setStatusName(TaskEnum.Status.getValueByKey(task.getStatus()));
            }

            // 补充计划信息
            Plan plan = planMap.get(task.getPlanId());
            if (plan != null) {
                taskDto.setPlanTitle(plan.getTitle());
                taskDto.setCategoryId(plan.getCatId());

                // 补充分类信息
                Category category = categoryMap.get(plan.getCatId());
                if (category != null) {
                    taskDto.setCategoryName(category.getName());
                }
            }

            taskDtoList.add(taskDto);
        }

        return taskDtoList;
    }

}
