package com.lendledger.service.notifier;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lendledger.config.VapidKeyProvider;
import com.lendledger.dto.push.PushPayload;
import com.lendledger.entity.PushSubscription;
import com.lendledger.repository.PushSubscriptionRepository;
import org.apache.http.HttpResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * Sends encrypted Web Push messages with the "web-push" library and our VAPID keys.
 * <p>
 * {@code @Async}: runs on a background thread, so a slow push service never slows down
 * the API request that caused the notification.
 * <p>
 * If the push service answers 404/410 the browser has unsubscribed (or the user cleared
 * site data), so we delete that subscription.
 */
@Component
public class WebPushSender {

    private static final Logger log = LoggerFactory.getLogger(WebPushSender.class);

    private final PushSubscriptionRepository subscriptionRepository;
    private final VapidKeyProvider vapid;
    private final ObjectMapper objectMapper;

    public WebPushSender(PushSubscriptionRepository subscriptionRepository, VapidKeyProvider vapid,
                         ObjectMapper objectMapper) {
        this.subscriptionRepository = subscriptionRepository;
        this.vapid = vapid;
        this.objectMapper = objectMapper;
    }

    @Async
    public void sendToUser(Long userId, PushPayload payload) {
        if (!vapid.isEnabled()) {
            return;
        }
        String json;
        try {
            json = objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            log.warn("Could not build push payload: {}", e.getMessage());
            return;
        }
        for (PushSubscription subscription : subscriptionRepository.findByUserId(userId)) {
            sendOne(subscription, json);
        }
    }

    private void sendOne(PushSubscription subscription, String json) {
        try {
            var message = new nl.martijndwars.webpush.Notification(subscription.getEndpoint(),
                    subscription.getP256dh(), subscription.getAuth(), json.getBytes(StandardCharsets.UTF_8));
            HttpResponse response = vapid.getPushService().send(message);
            int status = response.getStatusLine().getStatusCode();

            if (status == 404 || status == 410) {
                subscriptionRepository.delete(subscription);
                log.info("Removed expired push subscription {}", subscription.getId());
            } else if (status >= 400) {
                log.warn("Push service answered {} for subscription {}", status, subscription.getId());
            }
        } catch (Exception e) {
            log.warn("Push to subscription {} failed: {}", subscription.getId(), e.getMessage());
        }
    }
}
