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
        @Size(max = 150) String locationDetail,
        @NotNull @PastOrPresent LocalDate incidentDate,
        @Size(max = 1000) String verificationDetails
) {
    public UpdateItemRequest(
            String itemName,
            String description,
            Integer categoryId,
            Integer locationId,
            LocalDate incidentDate) {
        this(itemName, description, categoryId, locationId, null, incidentDate, null);
    }

    public UpdateItemRequest(
            String itemName,
            String description,
            Integer categoryId,
            Integer locationId,
            String locationDetail,
            LocalDate incidentDate) {
        this(itemName, description, categoryId, locationId, locationDetail, incidentDate, null);
    }
}
