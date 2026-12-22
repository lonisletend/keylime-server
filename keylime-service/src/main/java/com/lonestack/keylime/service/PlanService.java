package com.lonestack.keylime.service;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.PlanDto;

import java.util.List;

public interface PlanService {

    Result<PlanDto> getUserPlanById(Long id, Long userId);

    Result<List<PlanDto>> getUserPlanList(PlanDto planDto);

    Result<Void> addPlan(PlanDto planDto);

    Result<Void> updatePlan(PlanDto planDto);

    Result<Void> archivePlan(PlanDto planDto);

    Result<Void> deletePlan(PlanDto planDto);

    Result<Integer> refreshAllPlan();
}
