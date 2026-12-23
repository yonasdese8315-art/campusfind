package com.campusfind.notification.controller;

import com.campusfind.notification.dto.NotificationResponse;
import com.campusfind.security.CustomUserDetails;
import com.campusfind.notification.service.NotificationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** REST endpoints for a user's private notifications. */
@RestController
@RequestMapping("/api/notifications")
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
public class NotificationController {
    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<NotificationResponse> getMyNotifications(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return notificationService.getMyNotifications(userDetails.getUser().getUserId());
    }

    @GetMapping("/unread-count")
    public long getUnreadCount(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return notificationService.getUnreadCount(userDetails.getUser().getUserId());
    }

    @PatchMapping("/{notificationId}/read")
    public NotificationResponse markAsRead(
            @PathVariable Integer notificationId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return notificationService.markAsRead(notificationId, userDetails.getUser().getUserId());
    }

    @PatchMapping("/read-all")
    public int markAllAsRead(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return notificationService.markAllAsRead(userDetails.getUser().getUserId());
    }
}
