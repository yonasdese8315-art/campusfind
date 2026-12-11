package com.campusfind.category.controller;

import com.campusfind.category.dto.CategoryRequest;
import com.campusfind.category.dto.CategoryResponse;
import com.campusfind.category.service.CategoryService;
import com.campusfind.common.response.ApiResponse;
import com.campusfind.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/categories")
@PreAuthorize("hasRole('ADMIN')")
public class AdminCategoryController {
    private final CategoryService categoryService;

    public AdminCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CategoryResponse> createCategory(
            @AuthenticationPrincipal CustomUserDetails actor,
            @Valid @RequestBody CategoryRequest request) {
        Integer actorId = actor != null ? actor.getUserId() : null;
        return ApiResponse.ok("Category created", categoryService.createCategory(actorId, request));
    }

    @PutMapping("/{id}")
    public ApiResponse<CategoryResponse> updateCategory(
            @AuthenticationPrincipal CustomUserDetails actor,
            @PathVariable Integer id,
            @Valid @RequestBody CategoryRequest request) {
        Integer actorId = actor != null ? actor.getUserId() : null;
        return ApiResponse.ok("Category updated", categoryService.updateCategory(actorId, id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteCategory(
            @AuthenticationPrincipal CustomUserDetails actor,
            @PathVariable Integer id) {
        Integer actorId = actor != null ? actor.getUserId() : null;
        categoryService.deleteCategory(actorId, id);
        return ApiResponse.ok("Category deleted", null);
    }
}
