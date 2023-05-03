package com.lonestack.keylime.service.impl;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.common.groups.Insert;
import com.lonestack.keylime.common.groups.Query;
import com.lonestack.keylime.common.groups.Update;
import com.lonestack.keylime.dto.PlanDto;
import com.lonestack.keylime.enums.ErrorEnum;
import com.lonestack.keylime.mapper.PlanMapper;
import com.lonestack.keylime.model.Plan;
import com.lonestack.keylime.query.PlanQuery;
import com.lonestack.keylime.service.PlanService;
import com.lonestack.keylime.tools.BeanUtil;
import com.lonestack.keylime.tools.BizAssert;
import com.lonestack.keylime.tools.ValidateUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlanServiceImpl implements PlanService {

    private final PlanMapper planMapper;

    @Override
    public Result<List<PlanDto>> getUserPlanList(PlanDto planDto) {
        ValidateUtils.validate(planDto, Query.class);

        // TODO: refresh plan status

        PlanQuery query = BeanUtil.copy(planDto, PlanQuery::new);
        List<Plan> planList = planMapper.getList(query);
        return new Result<>(BeanUtil.copyList(planList, PlanDto::new));
    }

    @Override
    @Transactional
    public Result<Void> addPlan(PlanDto planDto) {
        ValidateUtils.validate(planDto, Insert.class);
        Plan plan = BeanUtil.copy(planDto, Plan::new);
        try {
            planMapper.insert(plan);
        } catch (DuplicateKeyException e) {
            throw ErrorEnum.PLAN_TITLE_EXIST.bizException();
        }
        return Result.voidTrue();
    }

    @Override
    @Transactional
    public Result<Void> updatePlan(PlanDto planDto) {
        ValidateUtils.validate(planDto, Update.class);
        Plan plan = BeanUtil.copy(planDto, Plan::new);
        try {
            int row = planMapper.updateById(plan);
            BizAssert.satisfy(row == 1, ErrorEnum.PLAN_UPDATE_FAILED);
        } catch (DuplicateKeyException e) {
            throw ErrorEnum.PLAN_TITLE_EXIST.bizException();
        }
        return Result.voidTrue();
    }
}
