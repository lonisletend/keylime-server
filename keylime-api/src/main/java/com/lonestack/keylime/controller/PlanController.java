package com.lonestack.keylime.controller;

import com.lonestack.keylime.auth.AuthenticationService;
import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.PlanDto;
import com.lonestack.keylime.model.User;
import com.lonestack.keylime.service.PlanService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/plan")
@RequiredArgsConstructor
public class PlanController {

    private final AuthenticationService authenticationService;

    private final PlanService planService;

    @RequestMapping("/list")
    public Result<List<PlanDto>> list(@RequestBody PlanDto planDto) {
        User user = authenticationService.getAuthedUserInfo();
        planDto.setUserId(user.getId());
        return planService.getUserPlanList(planDto);
    }

    @RequestMapping("/{id}")
    public Result<PlanDto> getById(@PathVariable("id") Long id) {
        User user = authenticationService.getAuthedUserInfo();
        return planService.getUserPlanById(id, user.getId());
    }

    @RequestMapping("/add")
    public Result<Void> add(@RequestBody PlanDto planDto) {
        User user = authenticationService.getAuthedUserInfo();
        planDto.setUserId(user.getId());
        return planService.addPlan(planDto);
    }

    @RequestMapping("update")
    public Result<Void> update(@RequestBody PlanDto planDto) {
        User user = authenticationService.getAuthedUserInfo();
        planDto.setUserId(user.getId());
        return planService.updatePlan(planDto);
    }

    @RequestMapping("/delete")
    public Result<Void> delete(@RequestBody PlanDto planDto) {
        User user = authenticationService.getAuthedUserInfo();
        planDto.setUserId(user.getId());
        return planService.deletePlan(planDto);
    }


}
