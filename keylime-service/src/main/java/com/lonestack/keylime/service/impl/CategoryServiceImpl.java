package com.lonestack.keylime.service.impl;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.common.groups.Delete;
import com.lonestack.keylime.common.groups.Insert;
import com.lonestack.keylime.common.groups.Update;
import com.lonestack.keylime.dto.CategoryDto;
import com.lonestack.keylime.enums.ErrorEnum;
import com.lonestack.keylime.mapper.CategoryMapper;
import com.lonestack.keylime.model.Category;
import com.lonestack.keylime.service.CategoryService;
import com.lonestack.keylime.tools.BeanUtil;
import com.lonestack.keylime.tools.BizAssert;
import com.lonestack.keylime.tools.ValidateUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;

    @Override
    public Result<List<CategoryDto>> getUserCategoryList(Long userId) {
        return new Result<>(BeanUtil.copyList(categoryMapper.getListByUserId(userId), CategoryDto::new));
    }

    @Override
    @Transactional
    public Result<Void> addCategory(CategoryDto categoryDto) {
        ValidateUtils.validate(categoryDto, Insert.class);
        try {
            categoryMapper.insert(BeanUtil.copy(categoryDto, Category::new));
        } catch (DuplicateKeyException e) {
            throw ErrorEnum.CATEGORY_NAME_EXIST.bizException();
        }
        return Result.voidTrue();
    }

    @Override
    @Transactional
    public Result<Void> updateCategory(CategoryDto categoryDto) {
        ValidateUtils.validate(categoryDto, Update.class);
        try {
            int row = categoryMapper.updateByIdAndUserId(BeanUtil.copy(categoryDto, Category::new));
            BizAssert.satisfy(row == 1, ErrorEnum.CATEGORY_UPDATE_FAILED);
        } catch (DuplicateKeyException e) {
            throw ErrorEnum.CATEGORY_NAME_EXIST.bizException();
        }
        return Result.voidTrue();
    }

    @Override
    public Result<Void> deleteCategory(CategoryDto categoryDto) {
        ValidateUtils.validate(categoryDto, Delete.class);
        int row = categoryMapper.deleteByIdAndUserId(BeanUtil.copy(categoryDto, Category::new));
        BizAssert.satisfy(row == 1, ErrorEnum.CATEGORY_DELETE_FAILED);
        return Result.voidTrue();
    }
}
