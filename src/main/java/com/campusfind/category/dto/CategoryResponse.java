package com.campusfind.category.dto;

public record CategoryResponse(
        Integer categoryId,
        String categoryName,
        String description
) {
}
