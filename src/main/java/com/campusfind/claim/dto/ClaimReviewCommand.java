package com.campusfind.claim.dto;

import com.campusfind.claim.entity.ClaimStatus;

/** Internal service command; IDs here are database primary keys, not public API identifiers. */
public record ClaimReviewCommand(
        Integer claimId,
        Integer reviewerUserId,
        ClaimStatus decision,
        String reviewNote
) {
}
