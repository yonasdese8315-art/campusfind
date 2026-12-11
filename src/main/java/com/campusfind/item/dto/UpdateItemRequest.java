package com.campusfind.item.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateItemRequest(
        @NotBlank @Size(max = 120) String itemName,
        @NotBlank @Size(max = 1000) String description,
        @NotNull Integer categoryId,
        Integer locationId,
        @NotNull @PastOrPresent LocalDate incidentDate
) {
}
