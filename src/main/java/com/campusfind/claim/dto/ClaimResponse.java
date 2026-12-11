package com.campusfind.claim.dto;

import com.campusfind.claim.entity.ClaimStatus;
import java.time.LocalDateTime;
import java.util.UUID;

/** API representation of a claim; does not expose database entity objects. */
public record ClaimResponse(
        UUID publicId,
        UUID reportPublicId,
        UUID claimantPublicId,
        String claimantName,
        String verificationAnswer,
        ClaimStatus status,
        UUID reviewedByPublicId,
        String reviewNote,
        LocalDateTime createdAt,
        LocalDateTime reviewedAt
) {
}
