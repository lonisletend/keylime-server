package com.lonestack.keylime.controller;

import com.lonestack.keylime.auth.AuthenticationService;
import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.RecurringTaskDeleteRequest;
import com.lonestack.keylime.dto.RecurringTaskDto;
import com.lonestack.keylime.model.User;
import com.lonestack.keylime.service.RecurringTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/recurring-task")
@RequiredArgsConstructor
public class RecurringTaskController {

    private final AuthenticationService authenticationService;
    private final RecurringTaskService recurringTaskService;

    @PostMapping("/list")
    public Result<List<RecurringTaskDto>> list(@RequestBody(required = false) RecurringTaskDto query) {
        User user = authenticationService.getAuthedUserInfo();
        Long planId = query != null ? query.getPlanId() : null;
        Integer status = query != null ? query.getStatus() : null;
        return recurringTaskService.list(user.getId(), planId, status);
    }

    @PostMapping("/add")
    public Result<RecurringTaskDto> add(@RequestBody RecurringTaskDto dto) {
        User user = authenticationService.getAuthedUserInfo();
        return recurringTaskService.add(user.getId(), dto);
    }

    @PostMapping("/update")
    public Result<RecurringTaskDto> update(@RequestBody RecurringTaskDto dto) {
        User user = authenticationService.getAuthedUserInfo();
        return recurringTaskService.update(user.getId(), dto);
    }

    @PostMapping("/toggle/{id}")
    public Result<RecurringTaskDto> toggle(@PathVariable("id") Long id) {
        User user = authenticationService.getAuthedUserInfo();
        return recurringTaskService.toggle(user.getId(), id);
    }

    @PostMapping("/delete")
    public Result<Void> delete(@RequestBody RecurringTaskDeleteRequest request) {
        User user = authenticationService.getAuthedUserInfo();
        return recurringTaskService.delete(user.getId(), request);
    }

    @PostMapping("/generate/{id}")
    public Result<Integer> generate(@PathVariable("id") Long id) {
        User user = authenticationService.getAuthedUserInfo();
        return recurringTaskService.generateNow(user.getId(), id);
    }
}
