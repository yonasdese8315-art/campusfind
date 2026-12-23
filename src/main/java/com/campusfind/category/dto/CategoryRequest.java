package com.campusfind.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(
        @NotBlank @Size(max = 50) String categoryName,
        @Size(max = 255) String description,
        Boolean active
) {
    public CategoryRequest(String categoryName, String description) {
        this(categoryName, description, null);
    }
}
