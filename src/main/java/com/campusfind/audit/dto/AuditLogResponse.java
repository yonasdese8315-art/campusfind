package com.campusfind.audit.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record AuditLogResponse(
        Integer logId,
        UUID publicId,
        Integer actorUserId,
        String actorEmail,
        String action,
        Integer targetUserId,
        String targetEmail,
        Integer reportId,
        String targetType,
        String targetId,
        String details,
        LocalDateTime createdAt
) {
}
