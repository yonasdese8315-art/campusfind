package com.campusfind.notification.service;

import com.campusfind.notification.dto.NotificationResponse;
import com.campusfind.claim.entity.Claim;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.notification.entity.Notification;
import com.campusfind.user.entity.User;
import com.campusfind.notification.entity.NotificationType;
import com.campusfind.notification.repository.NotificationRepository;
import com.campusfind.service.EmailService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {
    private final NotificationRepository notificationRepository;
    private final EmailService emailService;

    public NotificationServiceImpl(NotificationRepository notificationRepository, EmailService emailService) {
        this.notificationRepository = notificationRepository;
        this.emailService = emailService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> getMyNotifications(Integer userId) {
        return notificationRepository.findTop50ByUser_UserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long getUnreadCount(Integer userId) {
        return notificationRepository.countByUser_UserIdAndReadFalse(userId);
    }

    @Override
    @Transactional
    public NotificationResponse markAsRead(Integer notificationId, Integer userId) {
        Notification notification = notificationRepository.findByNotificationIdAndUser_UserId(notificationId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        notification.setRead(true);
        return toResponse(notificationRepository.save(notification));
    }

    @Override
    @Transactional
    public int markAllAsRead(Integer userId) {
        List<Notification> unread = notificationRepository.findByUser_UserIdAndReadFalseOrderByCreatedAtDesc(userId);
        unread.forEach(notification -> notification.setRead(true));
        notificationRepository.saveAll(unread);
        return unread.size();
    }

    @Override
    @Transactional
    public void createNotification(User user, ItemReport report, Claim claim,
                                   NotificationType type, String title, String message) {
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setReport(report);
        notification.setClaim(claim);
        notification.setNotificationType(type.name());
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setRead(false);
        notificationRepository.save(notification);

        String recipientEmail = user == null ? null : user.getEmail();
        if (recipientEmail != null && !recipientEmail.isBlank()) {
            if (TransactionSynchronizationManager.isActualTransactionActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        emailService.sendNotificationEmailAsync(recipientEmail, title, message);
                    }
                });
            } else {
                emailService.sendNotificationEmailAsync(recipientEmail, title, message);
            }
        }
    }

    private NotificationResponse toResponse(Notification notification) {
        return new NotificationResponse(notification.getNotificationId(),
                notification.getReport() == null ? null : notification.getReport().getPublicId(),
                notification.getClaim() == null ? null : notification.getClaim().getPublicId(),
                notification.getNotificationType(), notification.getTitle(), notification.getMessage(),
                notification.isRead(), notification.getCreatedAt());
    }
}
