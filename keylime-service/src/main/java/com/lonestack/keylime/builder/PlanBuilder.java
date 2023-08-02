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
            planDto.setCategoryName(categoryMap.get(plan.getCatId()).getName());

            planDto.setCurrDay((int) ((System.currentTimeMillis()/1000 - plan.getStartTime())/86400 + 1));
            BigDecimal currDayRatio = BigDecimal.valueOf(planDto.getCurrDay()).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(planDto.getExpDay()), 2, RoundingMode.HALF_UP);
            if (currDayRatio.compareTo(BigDecimal.ZERO) < 0) {
                planDto.setCurrDayRatio(BigDecimal.ZERO);
            } else if (currDayRatio.compareTo(BigDecimal.valueOf(100)) > 0) {
                planDto.setCurrDayRatio(BigDecimal.valueOf(100));
            } else {
                planDto.setCurrDayRatio(currDayRatio);
            }
            planDto.setComplNumRatio(BigDecimal.valueOf(planDto.getComplNum()).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(planDto.getExpNum()), 2, RoundingMode.HALF_UP));
            int countDownDay = planDto.getExpDay() - planDto.getCurrDay() + 1;
            planDto.setCountDownDay(Math.max(countDownDay, 0));
            planDto.setStatusName(statusMap.get(planDto.getStatus()));
            planDtoList.add(planDto);

        });
        return planDtoList;
    }

    public PlanDto buildPlanInfo() {
        PlanDto planDto = BeanUtil.copy(plan, PlanDto::new);
        planDto.setCategoryName(category.getName());
        int currDay = (int) ((System.currentTimeMillis()/1000 - plan.getStartTime())/86400 + 1);
        if (currDay < 0) {
            planDto.setCurrDay(0);
        } else if (currDay > planDto.getExpDay()){
            planDto.setCurrDay(planDto.getExpDay());
        } else {
            planDto.setCurrDay(currDay);
        }
        BigDecimal currDayRatio = BigDecimal.valueOf(planDto.getCurrDay()).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(planDto.getExpDay()), 2, RoundingMode.HALF_UP);
        if (currDayRatio.compareTo(BigDecimal.ZERO) < 0) {
            planDto.setCurrDayRatio(BigDecimal.ZERO);
        } else if (currDayRatio.compareTo(BigDecimal.valueOf(100)) > 0) {
            planDto.setCurrDayRatio(BigDecimal.valueOf(100));
        } else {
            planDto.setCurrDayRatio(currDayRatio);
        }
        planDto.setComplNumRatio(BigDecimal.valueOf(planDto.getComplNum()).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(planDto.getExpNum()), 2, RoundingMode.HALF_UP));

        return planDto;
    }


}
