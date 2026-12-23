package com.campusfind.category.service;

import com.campusfind.category.dto.CategoryRequest;
import com.campusfind.category.dto.CategoryResponse;

import java.util.List;

public interface CategoryService {
    List<CategoryResponse> getAllCategories();

    List<CategoryResponse> getAllCategoriesForAdmin();

    CategoryResponse getCategoryById(Integer categoryId);

    CategoryResponse createCategory(Integer actorUserId, CategoryRequest request);

    CategoryResponse updateCategory(Integer actorUserId, Integer categoryId, CategoryRequest request);

    CategoryResponse updateCategoryStatus(Integer actorUserId, Integer categoryId, boolean active);

    void deleteCategory(Integer actorUserId, Integer categoryId);
}
