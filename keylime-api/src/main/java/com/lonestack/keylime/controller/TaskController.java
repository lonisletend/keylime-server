package com.lonestack.keylime.controller;

import com.lonestack.keylime.auth.AuthenticationService;
import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.common.groups.Schedule;
import com.lonestack.keylime.dto.TaskDto;
import com.lonestack.keylime.dto.TaskTransferRequest;
import com.lonestack.keylime.enums.TaskEnum;
import com.lonestack.keylime.model.User;
import com.lonestack.keylime.service.TaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/task")
@RequiredArgsConstructor
public class TaskController {

    private final AuthenticationService authenticationService;

    private final TaskService taskService;

    @RequestMapping("/list")
    public Result<List<TaskDto>> list(@RequestBody TaskDto taskDto) {
        User user = authenticationService.getAuthedUserInfo();
        taskDto.setUserId(user.getId());
        return taskService.getPlanTaskList(taskDto);
    }

    @RequestMapping("/{id}")
    public Result<TaskDto> getById(@PathVariable("id") Long id) {
        User user = authenticationService.getAuthedUserInfo();
        return taskService.getById(TaskDto.builder().id(id).userId(user.getId()).build());
    }

    @RequestMapping("/add")
    public Result<Void> add(@RequestBody TaskDto taskDto) {
        User user = authenticationService.getAuthedUserInfo();
        taskDto.setUserId(user.getId());
        return taskService.addTask(taskDto);
    }

    @RequestMapping("/update")
    public Result<Void> update(@RequestBody TaskDto taskDto) {
        User user = authenticationService.getAuthedUserInfo();
        taskDto.setUserId(user.getId());
        return taskService.updateTask(taskDto);
    }

    @RequestMapping("/complete/{id}")
    public Result<Void> complete(@PathVariable("id") Long id) {
        User user = authenticationService.getAuthedUserInfo();
        TaskDto taskDto = TaskDto.builder().id(id).userId(user.getId()).status(TaskEnum.Status.FINISHED.getKey()).build();
        return taskService.updateTaskStatus(taskDto);
    }

    @RequestMapping("/cancel/{id}")
    public Result<Void> cancel(@PathVariable("id") Long id) {
        User user = authenticationService.getAuthedUserInfo();
        TaskDto taskDto = TaskDto.builder().id(id).userId(user.getId()).status(TaskEnum.Status.AWAIT.getKey()).build();
        return taskService.updateTaskStatus(taskDto);
    }

    @RequestMapping("/schedule")
    public Result<Void> schedule(@RequestBody @Validated(Schedule.class) TaskDto taskDto) {
        User user = authenticationService.getAuthedUserInfo();
        taskDto.setUserId(user.getId());
        taskDto.setStatus(TaskEnum.Status.SCHEDULING.getKey());
        return taskService.updateTask(taskDto);
    }

    @RequestMapping("/delete")
    public Result<Void> delete(@RequestBody TaskDto taskDto) {
        User user = authenticationService.getAuthedUserInfo();
        taskDto.setUserId(user.getId());
        return taskService.deleteTask(taskDto);
    }

    @PostMapping("/transfer")
    public Result<Void> transfer(@RequestBody TaskTransferRequest request) {
        User user = authenticationService.getAuthedUserInfo();
        return taskService.transferTask(user.getId(), request);
    }

}
