package com.lendledger.service;

import com.lendledger.dto.common.PageResponse;
import com.lendledger.dto.notification.NotificationResponse;
import com.lendledger.entity.User;
import com.lendledger.enums.NotificationType;
import org.springframework.data.domain.Pageable;

/**
 * Saves notifications and delivers them through every {@code Notifier} channel.
 */
public interface NotificationService {

    /** Save a notification for {@code recipient} and send it over all channels. */
    NotificationResponse notify(User recipient, NotificationType type, String title, String message, String link);

    PageResponse<NotificationResponse> list(Long userId, Pageable pageable);

    long unreadCount(Long userId);

    NotificationResponse markRead(Long userId, Long notificationId);

    /** @return how many notifications were marked as read */
    int markAllRead(Long userId);
}
