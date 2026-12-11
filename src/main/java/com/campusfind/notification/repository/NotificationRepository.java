package com.campusfind.notification.repository;

import com.campusfind.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {

    List<Notification> findByUser_UserIdOrderByCreatedAtDesc(Integer userId);

    List<Notification> findTop50ByUser_UserIdOrderByCreatedAtDesc(Integer userId);

    List<Notification> findByUser_UserIdAndReadFalseOrderByCreatedAtDesc(Integer userId);

    Optional<Notification> findByNotificationIdAndUser_UserId(Integer notificationId, Integer userId);

    long countByUser_UserIdAndReadFalse(Integer userId);
}
