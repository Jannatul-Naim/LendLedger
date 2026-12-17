package com.lendledger.service.notifier;

import com.lendledger.config.WebSocketConfig;
import com.lendledger.dto.notification.NotificationResponse;
import com.lendledger.entity.User;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/**
 * Real-time channel: sends the notification over WebSocket (STOMP) to the user's
 * private queue "/user/queue/notifications". Every open tab of that user receives it.
 * <p>
 * The "user" in convertAndSendToUser is the name of the STOMP session's Principal,
 * which we set to the user's email when the browser connects (StompAuthChannelInterceptor).
 */
@Component
public class WebSocketNotifier implements Notifier {

    private final SimpMessagingTemplate messagingTemplate;

    public WebSocketNotifier(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @Override
    public String channelName() {
        return "websocket";
    }

    @Override
    public void send(User recipient, NotificationResponse notification) {
        messagingTemplate.convertAndSendToUser(recipient.getEmail(), WebSocketConfig.NOTIFICATION_QUEUE, notification);
    }
}
