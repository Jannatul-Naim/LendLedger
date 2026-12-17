package com.lendledger.service;

import com.lendledger.dto.push.PushConfigResponse;
import com.lendledger.dto.push.PushSubscriptionRequest;

/**
 * Stores the browsers that want push notifications.
 */
public interface PushSubscriptionService {

    PushConfigResponse getConfig();

    void subscribe(Long userId, PushSubscriptionRequest request);

    void unsubscribe(Long userId, String endpoint);
}
