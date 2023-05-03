package com.lonestack.keylime.service;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.CategoryDto;

import java.util.List;

public interface CategoryService {

    Result<List<CategoryDto>> getUserCategoryList(Long userId);

    Result<Void> addCategory(CategoryDto categoryDto);

    Result<Void> updateCategory(CategoryDto categoryDto);

    Result<Void> deleteCategory(CategoryDto categoryDto);

}
