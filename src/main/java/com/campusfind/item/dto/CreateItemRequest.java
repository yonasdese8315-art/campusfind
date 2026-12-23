package com.campusfind.item.dto;

import com.campusfind.item.entity.ReportType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateItemRequest(
        @NotBlank @Size(max = 120) String itemName,
        @NotBlank @Size(max = 1000) String description,
        @NotNull ReportType reportType,
        @NotNull Integer categoryId,
        Integer locationId,
        @Size(max = 150) String locationDetail,
        @NotNull @PastOrPresent LocalDate incidentDate,
        @Size(max = 1000) String verificationDetails
) {
    public CreateItemRequest(
            String itemName,
            String description,
            ReportType reportType,
            Integer categoryId,
            Integer locationId,
            LocalDate incidentDate) {
        this(itemName, description, reportType, categoryId, locationId, null, incidentDate, null);
    }

    public CreateItemRequest(
            String itemName,
            String description,
            ReportType reportType,
            Integer categoryId,
            Integer locationId,
            String locationDetail,
            LocalDate incidentDate) {
        this(itemName, description, reportType, categoryId, locationId, locationDetail, incidentDate, null);
    }
}
