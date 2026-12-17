package com.lendledger.service.notifier;

import com.lendledger.dto.notification.NotificationResponse;
import com.lendledger.entity.User;

/**
 * STRATEGY PATTERN - one way ("channel") of delivering a notification.
 * <p>
 * NotificationService does not know HOW a notification travels. Spring injects a
 * {@code List<Notifier>} with every implementation it finds, and the service simply
 * calls {@link #send} on each one:
 * <ul>
 *   <li>{@link WebSocketNotifier} - instantly, to every open LendLedger tab (STOMP)</li>
 *   <li>{@link WebPushNotifier}  - as a system notification, even when the site is closed</li>
 * </ul>
 * A new channel (e.g. SMS) = one new class implementing this interface. Nothing else changes.
 */
public interface Notifier {

    /** Short name for log messages, e.g. "websocket". */
    String channelName();

    /** Deliver an already-saved notification to one user. Must not throw for delivery problems. */
    void send(User recipient, NotificationResponse notification);
}
