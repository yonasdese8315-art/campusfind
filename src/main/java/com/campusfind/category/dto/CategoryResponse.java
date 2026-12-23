package com.campusfind.category.dto;

public record CategoryResponse(
        Integer categoryId,
        String categoryName,
        String description,
        boolean active
) {
    public CategoryResponse(Integer categoryId, String categoryName, String description) {
        this(categoryId, categoryName, description, true);
    }
}
