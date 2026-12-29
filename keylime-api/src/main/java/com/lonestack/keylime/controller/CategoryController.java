package com.lonestack.keylime.controller;

import com.lonestack.keylime.auth.AuthenticationService;
import com.lonestack.keylime.common.Result;
import com.lonestack.keylime.dto.CategoryDto;
import com.lonestack.keylime.model.User;
import com.lonestack.keylime.service.CategoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/v1/category")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    private final AuthenticationService authenticationService;

    @GetMapping("/listAll")
    public Result<List<CategoryDto>> listAll() {
        User user = authenticationService.getAuthedUserInfo();
        return categoryService.getUserCategoryList(user.getId());
    }

    @PostMapping("/add")
    public Result<CategoryDto> add(@RequestBody CategoryDto categoryDto) {
        User user = authenticationService.getAuthedUserInfo();
        categoryDto.setUserId(user.getId());
        return categoryService.addCategory(categoryDto);
    }

    @PostMapping("/update")
    public Result<Void> update(@RequestBody CategoryDto categoryDto) {
        User user = authenticationService.getAuthedUserInfo();
        categoryDto.setUserId(user.getId());
        return categoryService.updateCategory(categoryDto);
    }

    @PostMapping("/delete")
    public Result<Void> delete(@RequestBody CategoryDto categoryDto) {
        User user = authenticationService.getAuthedUserInfo();
        categoryDto.setUserId(user.getId());
        return categoryService.deleteCategory(categoryDto);
    }

}
