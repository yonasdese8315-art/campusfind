package com.campusfind.dashboard.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record UserHistoryResponse(
        String eventType,
        UUID itemPublicId,
        UUID claimPublicId,
        String itemName,
        String action,
        String details,
        LocalDateTime createdAt
) { }
