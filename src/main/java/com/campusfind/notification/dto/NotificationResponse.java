package com.campusfind.notification.dto;

import java.time.LocalDateTime;
import java.util.UUID;

/** API representation of a notification. notificationId is the current entity's integer primary key. */
public record NotificationResponse(
        Integer notificationId,
        UUID reportPublicId,
        UUID claimPublicId,
        String notificationType,
        String title,
        String message,
        boolean read,
        LocalDateTime createdAt
) {
}
