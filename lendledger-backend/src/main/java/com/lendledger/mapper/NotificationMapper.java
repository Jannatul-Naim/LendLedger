package com.lendledger.mapper;

import com.lendledger.dto.notification.NotificationResponse;
import com.lendledger.entity.Notification;
import org.springframework.stereotype.Component;

/**
 * Converts Notification entities into NotificationResponse DTOs.
 */
@Component
public class NotificationMapper {

    public NotificationResponse toResponse(Notification n) {
        return new NotificationResponse(n.getId(), n.getType(), n.getTitle(), n.getMessage(), n.getLink(),
                n.isRead(), n.getCreatedAt());
    }
}
