package com.lendledger.dto.notification;

import com.lendledger.enums.NotificationType;

import java.time.LocalDateTime;

/**
 * A notification as the API (and the WebSocket) sends it.
 */
public record NotificationResponse(
        Long id,
        NotificationType type,
        String title,
        String message,
        String link,
        boolean read,
        LocalDateTime createdAt
) {
}
