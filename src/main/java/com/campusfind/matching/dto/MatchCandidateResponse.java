package com.campusfind.matching.dto;

import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportType;

import java.time.LocalDate;
import java.util.UUID;

public record MatchCandidateResponse(
        UUID publicId,
        String itemName,
        String categoryName,
        ReportType reportType,
        ItemStatus status,
        String locationName,
        LocalDate incidentDate,
        Integer matchScore
) {
}
