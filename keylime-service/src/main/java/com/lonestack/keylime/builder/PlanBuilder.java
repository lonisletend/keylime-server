package com.lonestack.keylime.builder;

import com.lonestack.keylime.dto.PlanDto;
import com.lonestack.keylime.enums.PlanEnum;
import com.lonestack.keylime.model.Category;
import com.lonestack.keylime.model.Plan;
import com.lonestack.keylime.tools.BeanUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class PlanBuilder {

    private Plan plan;

    private Category category;

    private List<Plan> planList;

    private List<Category> categoryList;

    public PlanBuilder(Plan plan, Category category) {
        this.plan = plan;
        this.category = category;
    }

    public PlanBuilder(List<Plan> planList, List<Category> categoryList) {
        this.planList = planList;
        this.categoryList = categoryList;
    }

    public List<PlanDto> buildPlanItemList() {
        Map<Long, Category> categoryMap = categoryList.stream().collect(Collectors.toMap(Category::getId, Function.identity(), (a, b) -> b));
        Map<Integer, String> statusMap = PlanEnum.Status.toMap();
        List<PlanDto> planDtoList = new ArrayList<>(planList.size());
        planList.forEach(plan -> {
            PlanDto planDto = BeanUtil.copy(plan, PlanDto::new);
            Category cat = categoryMap.get(plan.getCatId());
            planDto.setCategoryName(cat != null ? cat.getName() : "");

            int rawCurrDay = plan.getStartTime() != null
                    ? (int) ((System.currentTimeMillis() / 1000 - plan.getStartTime()) / 86400 + 1)
                    : 0;
            if (PlanEnum.Type.isLongTerm(plan.getType()) || plan.getExpDay() == null || plan.getExpDay() <= 0) {
                planDto.setCurrDay(Math.max(rawCurrDay, 0));
                planDto.setCurrDayRatio(BigDecimal.ZERO);
                planDto.setComplNumRatio(BigDecimal.ZERO);
                planDto.setCountDownDay(0);
            } else {
                planDto.setCurrDay(rawCurrDay);
                BigDecimal currDayRatio = BigDecimal.valueOf(planDto.getCurrDay())
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(planDto.getExpDay()), 2, RoundingMode.HALF_UP);
                if (currDayRatio.compareTo(BigDecimal.ZERO) < 0) {
                    planDto.setCurrDayRatio(BigDecimal.ZERO);
                } else if (currDayRatio.compareTo(BigDecimal.valueOf(100)) > 0) {
                    planDto.setCurrDayRatio(BigDecimal.valueOf(100));
                } else {
                    planDto.setCurrDayRatio(currDayRatio);
                }
                int complNum = planDto.getComplNum() != null ? planDto.getComplNum() : 0;
                if (planDto.getExpNum() != null && planDto.getExpNum() > 0) {
                    planDto.setComplNumRatio(BigDecimal.valueOf(complNum)
                            .multiply(BigDecimal.valueOf(100))
                            .divide(BigDecimal.valueOf(planDto.getExpNum()), 2, RoundingMode.HALF_UP));
                } else {
                    planDto.setComplNumRatio(BigDecimal.ZERO);
                }
                int countDownDay = planDto.getExpDay() - planDto.getCurrDay() + 1;
                planDto.setCountDownDay(Math.max(countDownDay, 0));
            }
            planDto.setStatusName(statusMap.get(planDto.getStatus()));
            planDtoList.add(planDto);

        });
        return planDtoList;
    }

    public PlanDto buildPlanInfo() {
        PlanDto planDto = BeanUtil.copy(plan, PlanDto::new);
        planDto.setCategoryName(category != null ? category.getName() : "");
        int rawCurrDay = plan.getStartTime() != null
                ? (int) ((System.currentTimeMillis() / 1000 - plan.getStartTime()) / 86400 + 1)
                : 0;
        if (PlanEnum.Type.isLongTerm(plan.getType()) || plan.getExpDay() == null || plan.getExpDay() <= 0) {
            planDto.setCurrDay(Math.max(rawCurrDay, 0));
            planDto.setCurrDayRatio(BigDecimal.ZERO);
            planDto.setComplNumRatio(BigDecimal.ZERO);
            planDto.setCountDownDay(0);
        } else {
            if (rawCurrDay < 0) {
                planDto.setCurrDay(0);
            } else if (rawCurrDay > planDto.getExpDay()) {
                planDto.setCurrDay(planDto.getExpDay());
            } else {
                planDto.setCurrDay(rawCurrDay);
            }
            BigDecimal currDayRatio = BigDecimal.valueOf(planDto.getCurrDay())
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(planDto.getExpDay()), 2, RoundingMode.HALF_UP);
            if (currDayRatio.compareTo(BigDecimal.ZERO) < 0) {
                planDto.setCurrDayRatio(BigDecimal.ZERO);
            } else if (currDayRatio.compareTo(BigDecimal.valueOf(100)) > 0) {
                planDto.setCurrDayRatio(BigDecimal.valueOf(100));
            } else {
                planDto.setCurrDayRatio(currDayRatio);
            }
            int complNum = planDto.getComplNum() != null ? planDto.getComplNum() : 0;
            if (planDto.getExpNum() != null && planDto.getExpNum() > 0) {
                planDto.setComplNumRatio(BigDecimal.valueOf(complNum)
                        .multiply(BigDecimal.valueOf(100))
                        .divide(BigDecimal.valueOf(planDto.getExpNum()), 2, RoundingMode.HALF_UP));
            } else {
                planDto.setComplNumRatio(BigDecimal.ZERO);
            }
            int countDownDay = planDto.getExpDay() - planDto.getCurrDay() + 1;
            planDto.setCountDownDay(Math.max(countDownDay, 0));
        }

        return planDto;
    }


}
