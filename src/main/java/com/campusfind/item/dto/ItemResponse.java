package com.campusfind.item.dto;

import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ItemResponse(
        Integer reportId,
        String itemName,
        String description,
        ReportType reportType,
        ItemStatus status,
        LocalDate incidentDate,
        Integer categoryId,
        String categoryName,
        Integer locationId,
        Integer reporterUserId,
        String reporterName,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
