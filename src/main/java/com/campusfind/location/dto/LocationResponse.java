package com.campusfind.location.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record LocationResponse(
        Integer locationId,
        String campusName,
        String locationCategory,
        String categoryLabel,
        String buildingName,
        String roomNumber,
        String description,
        boolean active,
        String displayName,
        BigDecimal latitude,
        BigDecimal longitude,
        boolean coordinatesVerified,
        String coordinateSource,
        LocalDateTime coordinatesVerifiedAt,
        Integer coordinatesVerifiedByUserId,
        boolean draft
) {
}
