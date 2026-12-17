package com.lendledger.service.notifier;

import com.lendledger.dto.notification.NotificationResponse;
import com.lendledger.dto.push.PushPayload;
import com.lendledger.entity.User;
import org.springframework.stereotype.Component;

/**
 * Browser push channel: the service worker shows a system notification,
 * even when no LendLedger tab is open. The actual (slow) HTTP sending happens
 * in the background in {@link WebPushSender}.
 */
@Component
public class WebPushNotifier implements Notifier {

    private final WebPushSender webPushSender;

    public WebPushNotifier(WebPushSender webPushSender) {
        this.webPushSender = webPushSender;
    }

    @Override
    public String channelName() {
        return "web-push";
    }

    @Override
    public void send(User recipient, NotificationResponse notification) {
        PushPayload payload = new PushPayload(notification.title(), notification.message(), notification.link(),
                "notification-" + notification.id());
        webPushSender.sendToUser(recipient.getId(), payload);
    }
}
