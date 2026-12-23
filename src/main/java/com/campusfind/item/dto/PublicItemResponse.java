package com.campusfind.item.dto;

import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;
import com.campusfind.item.entity.ReportReviewStatus;
import com.campusfind.item.entity.CustodyStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/** Public catalog representation; excludes reporter identity, internal IDs, and claim details. */
public record PublicItemResponse(
        UUID publicId,
        String itemName,
        String description,
        ReportType reportType,
        ItemStatus status,
        LocalDate incidentDate,
        String categoryName,
        String campusName,
        String locationCategory,
        String locationName,
        LocalDateTime createdAt,
        ReportReviewStatus reviewStatus,
        CustodyStatus custodyStatus,
        boolean reportedByViewer
) {
    public PublicItemResponse(UUID publicId, String itemName, String description, ReportType reportType,
                              ItemStatus status, LocalDate incidentDate, String categoryName,
                              String campusName, String locationCategory, String locationName,
                              String imageUrl, LocalDateTime createdAt) {
        this(publicId, itemName, description, reportType, status, incidentDate, categoryName,
                campusName, locationCategory, locationName, createdAt,
                ReportReviewStatus.APPROVED, null, false);
    }

    public PublicItemResponse(UUID publicId, String itemName, String description, ReportType reportType,
                              ItemStatus status, LocalDate incidentDate, String categoryName,
                              String campusName, String locationCategory, String locationName,
                              String imageUrl, LocalDateTime createdAt,
                              ReportReviewStatus reviewStatus, CustodyStatus custodyStatus) {
        this(publicId, itemName, description, reportType, status, incidentDate, categoryName,
                campusName, locationCategory, locationName, createdAt,
                reviewStatus, custodyStatus, false);
    }

    public static PublicItemResponse from(ItemResponse item) {
        return from(item, null);
    }

    public static PublicItemResponse from(ItemResponse item, Integer viewerUserId) {
        return new PublicItemResponse(
                item.publicId(),
                item.itemName(),
                item.description(),
                item.reportType(),
                item.status(),
                item.incidentDate(),
                item.categoryName(),
                item.campusName(),
                item.locationCategory(),
                item.buildingName(),
                item.createdAt(),
                item.reviewStatus(),
                item.custodyStatus(),
                viewerUserId != null && viewerUserId.equals(item.reporterUserId())
        );
    }
}
