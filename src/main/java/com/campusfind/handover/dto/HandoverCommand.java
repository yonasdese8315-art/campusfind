package com.campusfind.handover.dto;

import com.campusfind.handover.entity.HandoverType;

/** Internal service command; IDs here are database primary keys, not public API identifiers. */
public record HandoverCommand(
        Integer reportId,
        Integer claimId,
        Integer officerId,
        Integer officeId,
        HandoverType handoverType,
        String giverName,
        String recipientName,
        boolean identityVerified,
        String notes
) {
}
