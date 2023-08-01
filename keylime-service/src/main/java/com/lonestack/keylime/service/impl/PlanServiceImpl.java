package com.lonestack.keylime.service.impl;

import cn.hutool.core.date.DateUtil;
import com.lonestack.keylime.builder.PlanBuilder;
import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.common.groups.Delete;
import com.lonestack.keylime.common.groups.Insert;
import com.lonestack.keylime.common.groups.Query;
import com.lonestack.keylime.common.groups.Update;
import com.lonestack.keylime.dto.PlanDto;
import com.lonestack.keylime.enums.ErrorEnum;
import com.lonestack.keylime.enums.PlanEnum;
import com.lonestack.keylime.mapper.CategoryMapper;
import com.lonestack.keylime.mapper.PlanMapper;
import com.lonestack.keylime.model.Category;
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

    private final CategoryMapper categoryMapper;

    @Override
    public Result<PlanDto> getUserPlanById(Long id, Long userId) {
        BizAssert.satisfy(id != null, ErrorEnum.ILLEGAL_ARGUMENT, "计划Id不能为空!");
        BizAssert.satisfy(userId != null, ErrorEnum.ILLEGAL_ARGUMENT, "用户Id不能为空!");

        Plan plan = planMapper.getById(id);
        BizAssert.satisfy(plan != null && plan.getUserId().equals(userId), ErrorEnum.PLAN_NOT_EXIST);
        Category category = categoryMapper.getById(plan.getCatId());
        return new Result<>(new PlanBuilder(plan, category).buildPlanInfo());
    }

    @Override
    public Result<List<PlanDto>> getUserPlanList(PlanDto planDto) {
        ValidateUtils.validate(planDto, Query.class);

        // TODO: refresh plan status

        PlanQuery query = BeanUtil.copy(planDto, PlanQuery::new);
        List<Plan> planList = planMapper.getList(query);
        List<Category> categoryList = categoryMapper.getListByUserId(planDto.getUserId());
        return new Result<>(new PlanBuilder(planList, categoryList).buildPlanItemList());
    }

    @Override
    @Transactional
    public Result<Void> addPlan(PlanDto planDto) {
        ValidateUtils.validate(planDto, Insert.class);
        // validate user catId exist
        Category category = categoryMapper.getByIdAndUserId(planDto.getCatId(), planDto.getUserId());
        BizAssert.satisfy(category != null, ErrorEnum.PLAN_CATEGORY_NOT_EXIST);

        planDto.setType(PlanEnum.Type.DEFAULT.getKey());
        planDto.setComplNum(0);
        handlePlanDtoInfo(planDto);
        Plan plan = BeanUtil.copy(planDto, Plan::new);
        try {
            planMapper.insert(plan);
        } catch (DuplicateKeyException e) {
            throw ErrorEnum.PLAN_TITLE_EXIST.bizException();
        }
        return Result.voidTrue();
    }

    private void handlePlanDtoInfo(PlanDto planDto) {
        BizAssert.satisfy(planDto.getEndTime() > planDto.getStartTime(), ErrorEnum.PLAN_START_END_TIME_NOT_VALID);
        planDto.setExpDay((planDto.getEndTime() - planDto.getStartTime() + 1)/86400);
        if (DateUtil.currentSeconds() < planDto.getStartTime()) {
            planDto.setStatus(PlanEnum.Status.INITIALIZED.getKey());
        } else if (DateUtil.currentSeconds() >= planDto.getEndTime()) {
            planDto.setStatus(PlanEnum.Status.OVERDUE.getKey());
        } else {
            planDto.setStatus(PlanEnum.Status.IN_PROGRESS.getKey());
        }
    }

    @Override
    @Transactional
    public Result<Void> updatePlan(PlanDto planDto) {
        ValidateUtils.validate(planDto, Update.class);
        handlePlanDtoInfo(planDto);
        Plan plan = BeanUtil.copy(planDto, Plan::new);
        try {
            int row = planMapper.updateById(plan);
            BizAssert.satisfy(row == 1, ErrorEnum.PLAN_UPDATE_FAILED);
        } catch (DuplicateKeyException e) {
            throw ErrorEnum.PLAN_TITLE_EXIST.bizException();
        }
        return Result.voidTrue();
    }

    @Override
    @Transactional
    public Result<Void> deletePlan(PlanDto planDto) {
        ValidateUtils.validate(planDto, Delete.class);
        PlanQuery query = BeanUtil.copy(planDto, PlanQuery::new);
        int row = planMapper.deleteById(query);
        BizAssert.satisfy(row == 1, ErrorEnum.PLAN_DELETE_FAILED);
        return Result.voidTrue();
    }
}
