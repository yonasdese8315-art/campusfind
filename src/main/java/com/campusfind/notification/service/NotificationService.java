package com.campusfind.notification.service;

import com.campusfind.notification.dto.NotificationResponse;
import com.campusfind.claim.entity.Claim;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.user.entity.User;
import com.campusfind.notification.entity.NotificationType;

import java.util.List;

public interface NotificationService {
    List<NotificationResponse> getMyNotifications(Integer userId);
    long getUnreadCount(Integer userId);
    NotificationResponse markAsRead(Integer notificationId, Integer userId);
    int markAllAsRead(Integer userId);
    void createNotification(User user, ItemReport report, Claim claim,
                            NotificationType type, String title, String message);
}
