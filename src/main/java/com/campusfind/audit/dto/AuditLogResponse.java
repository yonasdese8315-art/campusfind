package com.campusfind.audit.dto;

import java.time.LocalDateTime;

public record AuditLogResponse(
        Integer logId,
        Integer actorUserId,
        String actorEmail,
        String action,
        Integer targetUserId,
        String targetEmail,
        Integer reportId,
        String details,
        LocalDateTime createdAt
) {
}
