package com.campusfind.handover.dto;

import com.campusfind.handover.entity.HandoverType;
import java.time.LocalDateTime;
import java.util.UUID;

/** API representation of an item handover. */
public record HandoverResponse(
        UUID publicId,
        UUID reportPublicId,
        UUID claimPublicId,
        UUID officerPublicId,
        Integer officeId,
        String officeName,
        HandoverType handoverType,
        String giverName,
        String recipientName,
        boolean identityVerified,
        LocalDateTime handoverDate,
        String notes
) {
}
