package com.lonestack.keylime.controller;

import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.model.Category;
import com.lonestack.keylime.model.User;
import com.lonestack.keylime.service.CategoryService;
import com.lonestack.keylime.auth.AuthenticationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/category")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    private final AuthenticationService authenticationService;

    @GetMapping("/listAll")
    public Result<List<Category>> listAll() {
        User user = authenticationService.getAuthedUserInfo();
        return categoryService.getUserCategoryList(user.getId());
    }

    @PostMapping("/add")
    public Result<Void> add(@RequestBody Category category) {
        User user = authenticationService.getAuthedUserInfo();
        category.setUserId(user.getId());
        return categoryService.addCategory(category);
    }

    @PostMapping("/update")
    public Result<Void> update(@RequestBody Category category) {
        User user = authenticationService.getAuthedUserInfo();
        category.setUserId(user.getId());
        return categoryService.updateCategory(category);
    }

    @PostMapping("/delete")
    public Result<Void> delete(@RequestBody Category category) {
        User user = authenticationService.getAuthedUserInfo();
        category.setUserId(user.getId());
        return categoryService.deleteCategory(category);
    }

}
