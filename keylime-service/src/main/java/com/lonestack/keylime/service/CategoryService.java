package com.lonestack.keylime.service;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.model.Category;

import java.util.List;

public interface CategoryService {

    public Result<List<Category>> getUserCategoryList(Long userId);

    public Result<Void> addCategory(Category category);

    public Result<Void> updateCategory(Category category);

    public Result<Void> deleteCategoryById(Category category);

}
