package com.campusfind.claim.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request body for submitting a claim against the report identified in the URL. */
public record ClaimRequest(
        @NotBlank(message = "Verification answer is required")
        @Size(max = 1000, message = "Verification answer must not exceed 1000 characters")
        String verificationAnswer
) {
}
