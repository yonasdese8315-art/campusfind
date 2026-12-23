package com.campusfind.item.dto;

import com.campusfind.item.entity.ItemReport;
import com.campusfind.location.entity.Location;
import org.springframework.stereotype.Component;

@Component
public class ItemMapper {
    public ItemResponse toResponse(ItemReport report) {
        return toResponse(report, null, null, 0, false);
    }

    public ItemResponse toResponse(
            ItemReport report,
            Location location,
            String imageUrl,
            int pendingClaimsCount,
            boolean hasApprovedClaim) {
        String formattedLocation = null;
        if (location != null) {
            formattedLocation = location.getFormattedName();
            if (report.getLocationDetail() != null && !report.getLocationDetail().isBlank()) {
                formattedLocation = formattedLocation + " (" + report.getLocationDetail().trim() + ")";
            }
        } else if (report.getLocationDetail() != null && !report.getLocationDetail().isBlank()) {
            formattedLocation = report.getLocationDetail().trim();
        }

        return new ItemResponse(
                report.getReportId(),
                report.getItemName(),
                report.getDescription(),
                report.getReportType(),
                report.getStatus(),
                report.getIncidentDate(),
                report.getCategory().getCategoryId(),
                report.getCategory().getCategoryName(),
                report.getLocationId(),
                formattedLocation,
                location != null ? location.getCampusName() : null,
                location != null ? location.getLocationCategory() : null,
                location != null ? location.getBuildingName() : null,
                location != null ? location.getRoomNumber() : null,
                report.getLocationDetail(),
                imageUrl,
                pendingClaimsCount,
                hasApprovedClaim,
                report.getUser().getUserId(),
                report.getUser().getFullName(),
                report.getCreatedAt(),
                report.getUpdatedAt(),
                report.getPublicId(),
                report.getReviewStatus(),
                report.getCustodyStatus(),
                report.getReviewedBy() == null ? null : report.getReviewedBy().getPublicId(),
                report.getReviewedAt(),
                report.getReviewNote(),
                report.getVerificationDetails()
        );
    }
}
