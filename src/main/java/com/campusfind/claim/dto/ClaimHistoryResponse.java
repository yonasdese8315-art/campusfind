package com.campusfind.claim.dto;

import com.campusfind.claim.entity.ClaimStatus;
import java.time.LocalDateTime;
import java.util.UUID;

public record ClaimHistoryResponse(
        String action,
        ClaimStatus fromStatus,
        ClaimStatus toStatus,
        UUID actorPublicId,
        String actorName,
        UUID assignedOfficerPublicId,
        String assignedOfficerName,
        String details,
        LocalDateTime createdAt
) {
}
