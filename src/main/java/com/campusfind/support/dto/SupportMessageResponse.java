package com.campusfind.support.dto;

import com.campusfind.support.entity.SupportMessageStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public record SupportMessageResponse(
        UUID publicId,
        String senderName,
        String senderEmail,
        String subject,
        String message,
        String caseReference,
        SupportMessageStatus status,
        LocalDateTime submittedAt,
        LocalDateTime updatedAt,
        String handledByName,
        LocalDateTime handledAt
) {
}
