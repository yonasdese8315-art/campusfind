package com.campusfind.claim.dto;

import com.campusfind.claim.entity.ClaimStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Officer decision for a pending claim. Service must allow only APPROVED or REJECTED. */
public record ClaimReviewRequest(
        @NotNull(message = "A claim decision is required")
        ClaimStatus decision,
        @Size(max = 1000, message = "Review note must not exceed 1000 characters")
        String reviewNote
) {
}
