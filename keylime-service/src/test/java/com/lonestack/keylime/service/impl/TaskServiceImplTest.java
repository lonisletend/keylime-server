package com.lonestack.keylime.service.impl;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.TaskDto;
import com.lonestack.keylime.dto.TaskTransferRequest;
import com.lonestack.keylime.enums.ErrorEnum;
import com.lonestack.keylime.enums.TaskEnum;
import com.lonestack.keylime.exception.BizException;
import com.lonestack.keylime.mapper.CategoryMapper;
import com.lonestack.keylime.mapper.PlanMapper;
import com.lonestack.keylime.mapper.TaskMapper;
import com.lonestack.keylime.model.Category;
import com.lonestack.keylime.model.Plan;
import com.lonestack.keylime.model.Task;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.dao.DuplicateKeyException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceImplTest {

    @Mock
    private TaskMapper taskMapper;

    @Mock
    private PlanMapper planMapper;

    @Mock
    private CategoryMapper categoryMapper;

    @InjectMocks
    private TaskServiceImpl taskService;

    @Test
    void updateTaskStatus_completingScheduledTaskIncrementsPlanAndSetsComplTime() {
        Task task = new Task();
        task.setId(10L);
        task.setPlanId(1L);
        task.setUserId(100L);
        task.setStatus(TaskEnum.Status.SCHEDULING.getKey());
        task.setScheduleTime(1766678400);

        Plan plan = new Plan();
        plan.setId(1L);
        plan.setComplNum(2);

        when(taskMapper.getById(10L)).thenReturn(task);
        when(planMapper.getById(1L)).thenReturn(plan);
        when(planMapper.completeIncrease(1L, 2)).thenReturn(1);
        when(taskMapper.updateById(any(Task.class))).thenReturn(1);

        TaskDto dto = TaskDto.builder()
                .id(10L)
                .userId(100L)
                .status(TaskEnum.Status.FINISHED.getKey())
                .build();

        taskService.updateTaskStatus(dto);

        verify(planMapper).completeIncrease(1L, 2);
        verify(planMapper, never()).completeDecrease(anyLong(), anyInt());

        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskMapper).updateById(captor.capture());
        assertEquals(TaskEnum.Status.FINISHED.getKey(), captor.getValue().getStatus());
        assertNotNull(captor.getValue().getComplTime());
        assertTrue(captor.getValue().getComplTime() > 0L);
    }

    @Test
    void updateTaskStatus_cancellingScheduledFinishedTaskRestoresToScheduling() {
        Task task = new Task();
        task.setId(11L);
        task.setPlanId(1L);
        task.setUserId(100L);
        task.setStatus(TaskEnum.Status.FINISHED.getKey());
        task.setScheduleTime(1766678400);

        Plan plan = new Plan();
        plan.setId(1L);
        plan.setComplNum(3);

        when(taskMapper.getById(11L)).thenReturn(task);
        when(planMapper.getById(1L)).thenReturn(plan);
        when(planMapper.completeDecrease(1L, 3)).thenReturn(1);
        when(taskMapper.updateById(any(Task.class))).thenReturn(1);

        TaskDto dto = TaskDto.builder()
                .id(11L)
                .userId(100L)
                .status(TaskEnum.Status.AWAIT.getKey())
                .build();

        taskService.updateTaskStatus(dto);

        verify(planMapper).completeDecrease(1L, 3);
        verify(planMapper, never()).completeIncrease(anyLong(), anyInt());

        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskMapper).updateById(captor.capture());
        assertEquals(TaskEnum.Status.SCHEDULING.getKey(), captor.getValue().getStatus());
        assertEquals(0L, captor.getValue().getComplTime());
    }

    @Test
    void updateTaskStatus_cancellingUnscheduledFinishedTaskRestoresToAwait() {
        Task task = new Task();
        task.setId(12L);
        task.setPlanId(1L);
        task.setUserId(100L);
        task.setStatus(TaskEnum.Status.FINISHED.getKey());
        task.setScheduleTime(0);

        Plan plan = new Plan();
        plan.setId(1L);
        plan.setComplNum(1);

        when(taskMapper.getById(12L)).thenReturn(task);
        when(planMapper.getById(1L)).thenReturn(plan);
        when(planMapper.completeDecrease(1L, 1)).thenReturn(1);
        when(taskMapper.updateById(any(Task.class))).thenReturn(1);

        TaskDto dto = TaskDto.builder()
                .id(12L)
                .userId(100L)
                .status(TaskEnum.Status.AWAIT.getKey())
                .build();

        taskService.updateTaskStatus(dto);

        verify(planMapper).completeDecrease(1L, 1);

        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskMapper).updateById(captor.capture());
        assertEquals(TaskEnum.Status.AWAIT.getKey(), captor.getValue().getStatus());
        assertEquals(0L, captor.getValue().getComplTime());
    }

    @Test
    void updateTaskStatus_cancellingAlreadySchedulingTaskIsNoOp() {
        Task task = new Task();
        task.setId(13L);
        task.setPlanId(1L);
        task.setUserId(100L);
        task.setStatus(TaskEnum.Status.SCHEDULING.getKey());
        task.setScheduleTime(1766678400);

        when(taskMapper.getById(13L)).thenReturn(task);

        TaskDto dto = TaskDto.builder()
                .id(13L)
                .userId(100L)
                .status(TaskEnum.Status.AWAIT.getKey())
                .build();

        taskService.updateTaskStatus(dto);

        verify(planMapper, never()).getById(anyLong());
        verify(planMapper, never()).completeDecrease(anyLong(), anyInt());
        verify(planMapper, never()).completeIncrease(anyLong(), anyInt());
        verify(taskMapper, never()).updateById(any(Task.class));
    }

    @Test
    void updateTask_reschedulingResetsRemindedFlag() {
        Task existing = new Task();
        existing.setId(14L);
        existing.setUserId(100L);
        existing.setScheduleTime(1766678400);
        existing.setReminded(1);

        when(taskMapper.getById(14L)).thenReturn(existing);
        when(taskMapper.updateById(any(Task.class))).thenReturn(1);

        TaskDto dto = TaskDto.builder()
                .id(14L)
                .userId(100L)
                .title("Updated schedule")
                .scheduleTime(1766682000)
                .build();

        taskService.updateTask(dto);

        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskMapper).updateById(captor.capture());
        assertEquals(0, captor.getValue().getReminded());
        assertEquals(1766682000, captor.getValue().getScheduleTime());
    }

    @Test
    void updateTask_editingWithoutScheduleChangePreservesReminded() {
        Task existing = new Task();
        existing.setId(15L);
        existing.setUserId(100L);
        existing.setScheduleTime(1766678400);
        existing.setReminded(1);

        when(taskMapper.getById(15L)).thenReturn(existing);
        when(taskMapper.updateById(any(Task.class))).thenReturn(1);

        TaskDto dto = TaskDto.builder()
                .id(15L)
                .userId(100L)
                .title("Updated title only")
                .build();

        taskService.updateTask(dto);

        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskMapper).updateById(captor.capture());
        assertNull(captor.getValue().getReminded());
    }

    @Test
    void transferTask_awaitTaskUpdatesPlanWithoutChangingComplNum() {
        Task task = Task.builder()
                .id(20L)
                .planId(1L)
                .userId(100L)
                .status(TaskEnum.Status.AWAIT.getKey())
                .isDeleted(0)
                .build();
        Plan targetPlan = Plan.builder()
                .id(2L)
                .userId(100L)
                .complNum(1)
                .isDeleted(0)
                .build();

        when(taskMapper.getById(20L)).thenReturn(task);
        when(planMapper.getById(2L)).thenReturn(targetPlan);
        when(taskMapper.updatePlanId(20L, 100L, 2L)).thenReturn(1);

        taskService.transferTask(100L, TaskTransferRequest.builder().id(20L).targetPlanId(2L).build());

        verify(taskMapper).updatePlanId(20L, 100L, 2L);
        verify(planMapper, never()).completeDecrease(anyLong(), anyInt());
        verify(planMapper, never()).completeIncrease(anyLong(), anyInt());
    }

    @Test
    void transferTask_finishedTaskUpdatesPlanAndTransfersComplNum() {
        Task task = Task.builder()
                .id(21L)
                .planId(1L)
                .userId(100L)
                .status(TaskEnum.Status.FINISHED.getKey())
                .isDeleted(0)
                .build();
        Plan sourcePlan = Plan.builder()
                .id(1L)
                .userId(100L)
                .complNum(3)
                .isDeleted(0)
                .build();
        Plan targetPlan = Plan.builder()
                .id(2L)
                .userId(100L)
                .complNum(1)
                .isDeleted(0)
                .build();

        when(taskMapper.getById(21L)).thenReturn(task);
        when(planMapper.getById(2L)).thenReturn(targetPlan);
        when(planMapper.getById(1L)).thenReturn(sourcePlan);
        when(taskMapper.updatePlanId(21L, 100L, 2L)).thenReturn(1);
        when(planMapper.completeDecrease(1L, 3)).thenReturn(1);
        when(planMapper.completeIncrease(2L, 1)).thenReturn(1);

        taskService.transferTask(100L, TaskTransferRequest.builder().id(21L).targetPlanId(2L).build());

        verify(taskMapper).updatePlanId(21L, 100L, 2L);
        verify(planMapper).completeDecrease(1L, 3);
        verify(planMapper).completeIncrease(2L, 1);
    }

    @Test
    void transferTask_samePlanIsNoOp() {
        Task task = Task.builder()
                .id(22L)
                .planId(1L)
                .userId(100L)
                .status(TaskEnum.Status.AWAIT.getKey())
                .isDeleted(0)
                .build();
        Plan samePlan = Plan.builder()
                .id(1L)
                .userId(100L)
                .isDeleted(0)
                .build();

        when(taskMapper.getById(22L)).thenReturn(task);
        when(planMapper.getById(1L)).thenReturn(samePlan);

        taskService.transferTask(100L, TaskTransferRequest.builder().id(22L).targetPlanId(1L).build());

        verify(taskMapper, never()).updatePlanId(anyLong(), anyLong(), anyLong());
        verify(planMapper, never()).completeDecrease(anyLong(), anyInt());
        verify(planMapper, never()).completeIncrease(anyLong(), anyInt());
    }

    @Test
    void transferTask_duplicateTitleInTargetPlanThrowsBizException() {
        Task task = Task.builder()
                .id(23L)
                .planId(1L)
                .userId(100L)
                .status(TaskEnum.Status.FINISHED.getKey())
                .isDeleted(0)
                .build();
        Plan targetPlan = Plan.builder()
                .id(2L)
                .userId(100L)
                .complNum(1)
                .isDeleted(0)
                .build();

        when(taskMapper.getById(23L)).thenReturn(task);
        when(planMapper.getById(2L)).thenReturn(targetPlan);
        when(taskMapper.updatePlanId(23L, 100L, 2L)).thenThrow(new DuplicateKeyException("dup"));

        BizException ex = assertThrows(
                BizException.class,
                () -> taskService.transferTask(100L, TaskTransferRequest.builder().id(23L).targetPlanId(2L).build())
        );
        assertEquals(ErrorEnum.TASK_TRANSFER_TITLE_EXIST.getCode(), ex.getCode());
        verify(planMapper, never()).completeDecrease(anyLong(), anyInt());
        verify(planMapper, never()).completeIncrease(anyLong(), anyInt());
    }

    @Test
    void transferTask_foreignOrDeletedTargetPlanThrowsBizException() {
        Task task = Task.builder()
                .id(24L)
                .planId(1L)
                .userId(100L)
                .status(TaskEnum.Status.AWAIT.getKey())
                .isDeleted(0)
                .build();
        Plan foreignPlan = Plan.builder()
                .id(2L)
                .userId(999L)
                .isDeleted(0)
                .build();
        Plan deletedPlan = Plan.builder()
                .id(3L)
                .userId(100L)
                .isDeleted(1)
                .build();

        when(taskMapper.getById(24L)).thenReturn(task);
        when(planMapper.getById(2L)).thenReturn(foreignPlan);
        when(planMapper.getById(3L)).thenReturn(deletedPlan);

        BizException exForeign = assertThrows(
                BizException.class,
                () -> taskService.transferTask(100L, TaskTransferRequest.builder().id(24L).targetPlanId(2L).build())
        );
        assertEquals(ErrorEnum.TASK_PLAN_NOT_EXIST.getCode(), exForeign.getCode());

        BizException exDeleted = assertThrows(
                BizException.class,
                () -> taskService.transferTask(100L, TaskTransferRequest.builder().id(24L).targetPlanId(3L).build())
        );
        assertEquals(ErrorEnum.TASK_PLAN_NOT_EXIST.getCode(), exDeleted.getCode());
        verify(taskMapper, never()).updatePlanId(anyLong(), anyLong(), anyLong());
    }

    @Test
    void getById_populatesPlanTitleAndCategoryInfo() {
        Task task = Task.builder()
                .id(30L)
                .planId(5L)
                .userId(100L)
                .title("Test task")
                .status(TaskEnum.Status.SCHEDULING.getKey())
                .build();
        Plan plan = Plan.builder()
                .id(5L)
                .userId(100L)
                .catId(8L)
                .title("My Plan")
                .isDeleted(0)
                .build();
        Category category = new Category();
        category.setId(8L);
        category.setUserId(100L);
        category.setName("Work");

        when(taskMapper.getById(30L)).thenReturn(task);
        when(planMapper.getById(5L)).thenReturn(plan);
        when(categoryMapper.getByIdAndUserId(8L, 100L)).thenReturn(category);

        Result<TaskDto> result = taskService.getById(TaskDto.builder().id(30L).userId(100L).build());

        assertNotNull(result.getData());
        assertEquals(TaskEnum.Status.SCHEDULING.getValue(), result.getData().getStatusName());
        assertEquals("My Plan", result.getData().getPlanTitle());
        assertEquals(8L, result.getData().getCategoryId());
        assertEquals("Work", result.getData().getCategoryName());
    }

    @Test
    void getById_ignoresDeletedOrMissingPlanGracefully() {
        Task task = Task.builder()
                .id(31L)
                .planId(6L)
                .userId(100L)
                .title("Task with deleted plan")
                .status(TaskEnum.Status.AWAIT.getKey())
                .build();
        Plan deletedPlan = Plan.builder()
                .id(6L)
                .userId(100L)
                .catId(9L)
                .title("Deleted Plan")
                .isDeleted(1)
                .build();

        when(taskMapper.getById(31L)).thenReturn(task);
        when(planMapper.getById(6L)).thenReturn(deletedPlan);

        Result<TaskDto> result = taskService.getById(TaskDto.builder().id(31L).userId(100L).build());

        assertNotNull(result.getData());
        assertNull(result.getData().getPlanTitle());
        assertNull(result.getData().getCategoryId());
        assertNull(result.getData().getCategoryName());
        verify(categoryMapper, never()).getByIdAndUserId(anyLong(), anyLong());
    }
}
