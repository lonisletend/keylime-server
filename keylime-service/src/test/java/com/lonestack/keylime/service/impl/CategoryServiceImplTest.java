package com.lonestack.keylime.service.impl;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.CategoryDto;
import com.lonestack.keylime.enums.ErrorEnum;
import com.lonestack.keylime.exception.BizException;
import com.lonestack.keylime.mapper.CategoryMapper;
import com.lonestack.keylime.mapper.PlanMapper;
import com.lonestack.keylime.model.Category;
import com.lonestack.keylime.model.CategoryPlanCount;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryMapper categoryMapper;

    @Mock
    private PlanMapper planMapper;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    @Test
    void getUserCategoryList_populatesAggregatedPlanCounts() {
        Category c1 = Category.builder().id(1L).name("Work").userId(100L).build();
        Category c2 = Category.builder().id(2L).name("Life").userId(100L).build();
        when(categoryMapper.getListByUserId(100L)).thenReturn(List.of(c1, c2));
        when(planMapper.countGroupByCatId(100L)).thenReturn(List.of(new CategoryPlanCount(1L, 4)));

        List<CategoryDto> list = categoryService.getUserCategoryList(100L).getData();

        assertEquals(2, list.size());
        assertEquals(4, list.get(0).getPlanCount());
        assertEquals(0, list.get(1).getPlanCount());
    }

    @Test
    void addCategory_trimsNameReturnsIdAndRejectsInvalidOrDuplicate() {
        doAnswer(inv -> {
            Category arg = inv.getArgument(0);
            arg.setId(9L);
            return 1;
        }).when(categoryMapper).insert(any(Category.class));

        Result<CategoryDto> res = categoryService.addCategory(
                CategoryDto.builder().name("  学习  ").userId(100L).build()
        );
        assertEquals(9L, res.getData().getId());
        assertEquals("学习", res.getData().getName());
        assertEquals(0, res.getData().getPlanCount());

        assertThrows(IllegalArgumentException.class, () -> categoryService.addCategory(
                CategoryDto.builder().name("   ").userId(100L).build()
        ));

        BizException tooLong = assertThrows(BizException.class, () -> categoryService.addCategory(
                CategoryDto.builder().name("a".repeat(33)).userId(100L).build()
        ));
        assertEquals(ErrorEnum.ILLEGAL_ARGUMENT.getCode(), tooLong.getCode());
    }

    @Test
    void updateCategory_trimsNameAndMapsDuplicateKey() {
        when(categoryMapper.updateByIdAndUserId(any(Category.class))).thenReturn(1);
        categoryService.updateCategory(CategoryDto.builder().id(1L).name("  工作  ").userId(100L).build());

        ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
        verify(categoryMapper).updateByIdAndUserId(captor.capture());
        assertEquals("工作", captor.getValue().getName());

        when(categoryMapper.updateByIdAndUserId(any(Category.class))).thenThrow(new DuplicateKeyException("dup"));
        BizException ex = assertThrows(BizException.class, () -> categoryService.updateCategory(
                CategoryDto.builder().id(1L).name("生活").userId(100L).build()
        ));
        assertEquals(ErrorEnum.CATEGORY_NAME_EXIST.getCode(), ex.getCode());
    }

    @Test
    void deleteCategory_emptyCategoryDeletesDirectly() {
        when(categoryMapper.getByIdAndUserId(1L, 100L)).thenReturn(Category.builder().id(1L).userId(100L).build());
        when(planMapper.countByUserIdAndCatId(100L, 1L)).thenReturn(0);
        when(categoryMapper.deleteByIdAndUserId(any(Category.class))).thenReturn(1);

        categoryService.deleteCategory(CategoryDto.builder().id(1L).userId(100L).build());

        verify(planMapper, never()).updateCatIdByUserIdAndCatId(anyLong(), anyLong(), anyLong());
        verify(categoryMapper).deleteByIdAndUserId(any(Category.class));
    }

    @Test
    void deleteCategory_withPlansRequiresTargetCategory() {
        when(categoryMapper.getByIdAndUserId(1L, 100L)).thenReturn(Category.builder().id(1L).userId(100L).build());
        when(planMapper.countByUserIdAndCatId(100L, 1L)).thenReturn(3);

        BizException ex = assertThrows(BizException.class, () -> categoryService.deleteCategory(
                CategoryDto.builder().id(1L).userId(100L).build()
        ));
        assertEquals(ErrorEnum.CATEGORY_HAS_PLANS.getCode(), ex.getCode());
        verify(categoryMapper, never()).deleteByIdAndUserId(any(Category.class));
    }

    @Test
    void deleteCategory_migratesPlansBeforeDeleting() {
        when(categoryMapper.getByIdAndUserId(1L, 100L)).thenReturn(Category.builder().id(1L).userId(100L).build());
        when(categoryMapper.getByIdAndUserId(2L, 100L)).thenReturn(Category.builder().id(2L).userId(100L).build());
        when(planMapper.countByUserIdAndCatId(100L, 1L)).thenReturn(2);
        when(planMapper.updateCatIdByUserIdAndCatId(100L, 1L, 2L)).thenReturn(2);
        when(categoryMapper.deleteByIdAndUserId(any(Category.class))).thenReturn(1);

        categoryService.deleteCategory(CategoryDto.builder().id(1L).targetCatId(2L).userId(100L).build());

        verify(planMapper).updateCatIdByUserIdAndCatId(100L, 1L, 2L);
        verify(categoryMapper).deleteByIdAndUserId(any(Category.class));
    }

    @Test
    void deleteCategory_rejectsSelfOrMissingTargetCategory() {
        when(categoryMapper.getByIdAndUserId(1L, 100L)).thenReturn(Category.builder().id(1L).userId(100L).build());
        when(categoryMapper.getByIdAndUserId(99L, 100L)).thenReturn(null);
        when(planMapper.countByUserIdAndCatId(100L, 1L)).thenReturn(1);

        BizException selfEx = assertThrows(BizException.class, () -> categoryService.deleteCategory(
                CategoryDto.builder().id(1L).targetCatId(1L).userId(100L).build()
        ));
        assertEquals(ErrorEnum.ILLEGAL_ARGUMENT.getCode(), selfEx.getCode());

        BizException missingEx = assertThrows(BizException.class, () -> categoryService.deleteCategory(
                CategoryDto.builder().id(1L).targetCatId(99L).userId(100L).build()
        ));
        assertEquals(ErrorEnum.CATEGORY_TARGET_NOT_EXIST.getCode(), missingEx.getCode());
        verify(planMapper, never()).updateCatIdByUserIdAndCatId(anyLong(), anyLong(), anyLong());
        verify(categoryMapper, never()).deleteByIdAndUserId(any(Category.class));
    }
}
