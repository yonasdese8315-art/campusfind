package com.campusfind.claim.dto;

import java.time.LocalDateTime;

/** Public metadata only. Never expose the server-side storage path. */
public record ClaimEvidenceResponse(
        Integer evidenceId,
        String fileType,
        LocalDateTime uploadedAt
) {
}
