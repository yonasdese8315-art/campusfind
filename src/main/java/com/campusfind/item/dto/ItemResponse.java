package com.campusfind.item.dto;

import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.entity.ReportReviewStatus;
import com.campusfind.item.entity.CustodyStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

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
        String locationName,
        String campusName,
        String locationCategory,
        String buildingName,
        String roomNumber,
        String locationDetail,
        String imageUrl,
        Integer pendingClaimsCount,
        Boolean hasApprovedClaim,
        Integer reporterUserId,
        String reporterName,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        UUID publicId,
        ReportReviewStatus reviewStatus,
        CustodyStatus custodyStatus,
        UUID reviewedByPublicId,
        LocalDateTime reviewedAt,
        String reviewNote,
        String verificationDetails
) {
    public ItemResponse(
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
            LocalDateTime updatedAt,
            UUID publicId) {
        this(
                reportId,
                itemName,
                description,
                reportType,
                status,
                incidentDate,
                categoryId,
                categoryName,
                locationId,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                0,
                Boolean.FALSE,
                reporterUserId,
                reporterName,
                createdAt,
                updatedAt,
                publicId,
                ReportReviewStatus.APPROVED,
                null,
                null,
                null,
                null,
                null
        );
    }
}
