package com.lonestack.keylime.service.impl;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.common.groups.Delete;
import com.lonestack.keylime.common.groups.Insert;
import com.lonestack.keylime.common.groups.Update;
import com.lonestack.keylime.dto.CategoryDto;
import com.lonestack.keylime.enums.ErrorEnum;
import com.lonestack.keylime.mapper.CategoryMapper;
import com.lonestack.keylime.mapper.PlanMapper;
import com.lonestack.keylime.model.Category;
import com.lonestack.keylime.model.CategoryPlanCount;
import com.lonestack.keylime.service.CategoryService;
import com.lonestack.keylime.tools.BeanUtil;
import com.lonestack.keylime.tools.BizAssert;
import com.lonestack.keylime.tools.ValidateUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private static final int MAX_NAME_LENGTH = 32;

    private final CategoryMapper categoryMapper;
    private final PlanMapper planMapper;

    @Override
    public Result<List<CategoryDto>> getUserCategoryList(Long userId) {
        List<Category> list = categoryMapper.getListByUserId(userId);
        List<CategoryDto> dtoList = BeanUtil.copyList(list, CategoryDto::new);
        if (dtoList == null || dtoList.isEmpty()) {
            return new Result<>(Collections.emptyList());
        }
        List<CategoryPlanCount> counts = planMapper.countGroupByCatId(userId);
        Map<Long, Integer> countMap = counts == null
                ? Collections.emptyMap()
                : counts.stream()
                        .filter(c -> c.getCatId() != null)
                        .collect(Collectors.toMap(
                                CategoryPlanCount::getCatId,
                                c -> c.getPlanCount() != null ? c.getPlanCount() : 0,
                                Integer::sum
                        ));
        for (CategoryDto dto : dtoList) {
            dto.setPlanCount(countMap.getOrDefault(dto.getId(), 0));
        }
        return new Result<>(dtoList);
    }

    @Override
    @Transactional
    public Result<CategoryDto> addCategory(CategoryDto categoryDto) {
        ValidateUtils.validate(categoryDto, Insert.class);
        String name = normalizeAndValidateName(categoryDto.getName());
        Category category = Category.builder()
                .name(name)
                .userId(categoryDto.getUserId())
                .build();
        try {
            categoryMapper.insert(category);
        } catch (DuplicateKeyException e) {
            throw ErrorEnum.CATEGORY_NAME_EXIST.bizException();
        }
        CategoryDto result = CategoryDto.builder()
                .id(category.getId())
                .name(name)
                .userId(categoryDto.getUserId())
                .planCount(0)
                .build();
        return new Result<>(result);
    }

    @Override
    @Transactional
    public Result<Void> updateCategory(CategoryDto categoryDto) {
        ValidateUtils.validate(categoryDto, Update.class);
        String name = normalizeAndValidateName(categoryDto.getName());
        Category update = Category.builder()
                .id(categoryDto.getId())
                .name(name)
                .userId(categoryDto.getUserId())
                .build();
        try {
            int row = categoryMapper.updateByIdAndUserId(update);
            BizAssert.satisfy(row == 1, ErrorEnum.CATEGORY_UPDATE_FAILED);
        } catch (DuplicateKeyException e) {
            throw ErrorEnum.CATEGORY_NAME_EXIST.bizException();
        }
        return Result.voidTrue();
    }

    @Override
    @Transactional
    public Result<Void> deleteCategory(CategoryDto categoryDto) {
        ValidateUtils.validate(categoryDto, Delete.class);
        Long userId = categoryDto.getUserId();
        Long catId = categoryDto.getId();

        Category existing = categoryMapper.getByIdAndUserId(catId, userId);
        BizAssert.satisfy(existing != null, ErrorEnum.CATEGORY_DELETE_FAILED);

        int planCount = planMapper.countByUserIdAndCatId(userId, catId);
        if (planCount > 0) {
            Long targetCatId = categoryDto.getTargetCatId();
            if (targetCatId == null) {
                throw ErrorEnum.CATEGORY_HAS_PLANS.bizException("（共 " + planCount + " 个计划）");
            }
            BizAssert.satisfy(!targetCatId.equals(catId), ErrorEnum.ILLEGAL_ARGUMENT, "不能迁移到当前分类!");
            Category target = categoryMapper.getByIdAndUserId(targetCatId, userId);
            BizAssert.satisfy(target != null, ErrorEnum.CATEGORY_TARGET_NOT_EXIST);
            try {
                planMapper.updateCatIdByUserIdAndCatId(userId, catId, targetCatId);
            } catch (DuplicateKeyException e) {
                throw ErrorEnum.PLAN_TITLE_EXIST.bizException("迁移失败：目标分类下存在同名计划!");
            }
        }

        int row = categoryMapper.deleteByIdAndUserId(Category.builder().id(catId).userId(userId).build());
        BizAssert.satisfy(row == 1, ErrorEnum.CATEGORY_DELETE_FAILED);
        return Result.voidTrue();
    }

    private String normalizeAndValidateName(String rawName) {
        String name = rawName == null ? "" : rawName.trim();
        BizAssert.satisfy(!name.isEmpty() && name.length() <= MAX_NAME_LENGTH,
                ErrorEnum.ILLEGAL_ARGUMENT, "分类名称长度需在 1~" + MAX_NAME_LENGTH + " 个字符之间!");
        return name;
    }
}
