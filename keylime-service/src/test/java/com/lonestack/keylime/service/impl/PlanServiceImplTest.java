package com.lonestack.keylime.service.impl;

import com.lonestack.keylime.builder.PlanBuilder;
import com.lonestack.keylime.dto.PlanDto;
import com.lonestack.keylime.enums.PlanEnum;
import com.lonestack.keylime.mapper.CategoryMapper;
import com.lonestack.keylime.mapper.PlanMapper;
import com.lonestack.keylime.model.Category;
import com.lonestack.keylime.model.Plan;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlanServiceImplTest {

    @Mock
    private PlanMapper planMapper;

    @Mock
    private CategoryMapper categoryMapper;

    @InjectMocks
    private PlanServiceImpl planService;

    @Test
    void addPlan_longTermSetsZeroEndTimeExpDayExpNumAndInProgress() {
        Category cat = new Category();
        cat.setId(1L);
        cat.setName("日常");
        when(categoryMapper.getByIdAndUserId(1L, 100L)).thenReturn(cat);
        when(planMapper.insert(any(Plan.class))).thenReturn(1);

        int nowSec = (int) (System.currentTimeMillis() / 1000L);
        PlanDto dto = PlanDto.builder()
                .title("日常习惯")
                .description("长期习惯")
                .catId(1L)
                .priority(0)
                .type(PlanEnum.Type.LONG_TERM.getKey())
                .startTime(nowSec - 3600)
                .userId(100L)
                .build();

        planService.addPlan(dto);

        ArgumentCaptor<Plan> captor = ArgumentCaptor.forClass(Plan.class);
        verify(planMapper).insert(captor.capture());
        Plan saved = captor.getValue();
        assertEquals(PlanEnum.Type.LONG_TERM.getKey(), saved.getType());
        assertEquals(0, saved.getEndTime());
        assertEquals(0, saved.getExpDay());
        assertEquals(0, saved.getExpNum());
        assertEquals(PlanEnum.Status.IN_PROGRESS.getKey(), saved.getStatus());
    }

    @Test
    void refreshAllPlan_doesNotCompleteOrOverdueLongTermPlan() {
        Plan longTerm = Plan.builder()
                .id(1L).userId(100L).type(PlanEnum.Type.LONG_TERM.getKey())
                .status(PlanEnum.Status.IN_PROGRESS.getKey())
                .complNum(10).expNum(0).startTime(1000).endTime(0)
                .build();
        when(planMapper.getRefreshList()).thenReturn(List.of(longTerm));

        int updated = planService.refreshAllPlan().getData();

        assertEquals(0, updated);
        verify(planMapper, never()).updateById(any(Plan.class));
    }

    @Test
    void planBuilder_handlesLongTermWithoutDivideByZero() {
        int nowSec = (int) (System.currentTimeMillis() / 1000L);
        Plan longTerm = Plan.builder()
                .id(1L).userId(100L).catId(2L).type(PlanEnum.Type.LONG_TERM.getKey())
                .status(PlanEnum.Status.IN_PROGRESS.getKey())
                .complNum(5).expNum(0).expDay(0).startTime(nowSec - 2 * 86400).endTime(0)
                .build();
        Category cat = new Category();
        cat.setId(2L);
        cat.setName("习惯");

        PlanDto info = new PlanBuilder(longTerm, cat).buildPlanInfo();
        assertEquals(BigDecimal.ZERO, info.getCurrDayRatio());
        assertEquals(BigDecimal.ZERO, info.getComplNumRatio());
        assertEquals(0, info.getCountDownDay());
        assertEquals(3, info.getCurrDay());

        List<PlanDto> list = new PlanBuilder(List.of(longTerm), List.of()).buildPlanItemList();
        assertEquals("", list.get(0).getCategoryName());
        assertEquals(BigDecimal.ZERO, list.get(0).getComplNumRatio());
    }
}
