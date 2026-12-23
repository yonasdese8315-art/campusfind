package com.campusfind.notification.service;

import com.campusfind.claim.entity.Claim;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.notification.entity.Notification;
import com.campusfind.notification.entity.NotificationType;
import com.campusfind.notification.repository.NotificationRepository;
import com.campusfind.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {
    @Mock NotificationRepository notificationRepository;
    @Mock com.campusfind.service.EmailService emailService;
    @InjectMocks NotificationServiceImpl service;

    @Test void unreadCountComesFromCurrentUsersNotifications() {
        when(notificationRepository.countByUser_UserIdAndReadFalse(4)).thenReturn(3L);
        assertEquals(3L, service.getUnreadCount(4));
        verify(notificationRepository).countByUser_UserIdAndReadFalse(4);
    }

    @Test void markAsReadSetsReadFlagAndSaves() {
        Notification notification = new Notification();
        notification.setNotificationId(12);
        notification.setNotificationType("CLAIM_UPDATE");
        notification.setTitle("Claim updated");
        notification.setMessage("Your claim was reviewed");
        notification.setRead(false);
        when(notificationRepository.findByNotificationIdAndUser_UserId(12, 4)).thenReturn(Optional.of(notification));
        when(notificationRepository.save(notification)).thenReturn(notification);

        var response = service.markAsRead(12, 4);

        assertTrue(notification.isRead());
        assertTrue(response.read());
        verify(notificationRepository).save(notification);
    }

    @Test void userCannotMarkAnotherUsersNotificationAsRead() {
        when(notificationRepository.findByNotificationIdAndUser_UserId(12, 4)).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> service.markAsRead(12, 4));
        verify(notificationRepository, never()).save(any());
    }

    @Test void markAllAsReadUpdatesOnlyUnreadRowsForUser() {
        Notification first = new Notification();
        Notification second = new Notification();
        when(notificationRepository.findByUser_UserIdAndReadFalseOrderByCreatedAtDesc(4))
                .thenReturn(List.of(first, second));
        when(notificationRepository.saveAll(anyList())).thenReturn(List.of(first, second));

        int changed = service.markAllAsRead(4);

        assertEquals(2, changed);
        assertTrue(first.isRead());
        assertTrue(second.isRead());
        verify(notificationRepository).saveAll(List.of(first, second));
    }

    @Test void createNotificationPersistsUnreadNotificationWithType() {
        User user = mock(User.class);
        when(user.getEmail()).thenReturn("student@campusfind.edu");
        ItemReport report = mock(ItemReport.class);
        Claim claim = mock(Claim.class);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        service.createNotification(user, report, claim, NotificationType.CLAIM_UPDATE,
                "Claim approved", "Your claim was approved");

        verify(notificationRepository).save(argThat(n -> n.getUser() == user
                && n.getReport() == report && n.getClaim() == claim
                && "CLAIM_UPDATE".equals(n.getNotificationType())
                && !n.isRead()));
        verify(emailService).sendNotificationEmailAsync(
                "student@campusfind.edu", "Claim approved", "Your claim was approved");
    }
}
