package com.lendledger.service.impl;

import com.lendledger.config.VapidKeyProvider;
import com.lendledger.dto.push.PushConfigResponse;
import com.lendledger.dto.push.PushSubscriptionRequest;
import com.lendledger.entity.PushSubscription;
import com.lendledger.entity.User;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.repository.PushSubscriptionRepository;
import com.lendledger.repository.UserRepository;
import com.lendledger.service.PushSubscriptionService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;

/**
 * One row per browser. The "endpoint" (a URL at Google/Mozilla/Apple) identifies the browser.
 * If someone else logs in on the same browser, the row is moved to the new user.
 */
@Service
public class PushSubscriptionServiceImpl implements PushSubscriptionService {

    private final PushSubscriptionRepository subscriptionRepository;
    private final UserRepository userRepository;
    private final VapidKeyProvider vapid;

    public PushSubscriptionServiceImpl(PushSubscriptionRepository subscriptionRepository,
                                       UserRepository userRepository,
                                       VapidKeyProvider vapid) {
        this.subscriptionRepository = subscriptionRepository;
        this.userRepository = userRepository;
        this.vapid = vapid;
    }

    @Override
    public PushConfigResponse getConfig() {
        return new PushConfigResponse(vapid.isEnabled(), vapid.isEnabled() ? vapid.getPublicKey() : null);
    }

    @Override
    @Transactional
    public void subscribe(Long userId, PushSubscriptionRequest request) {
        if (!vapid.isEnabled()) {
            throw new BusinessRuleException("Browser notifications are turned off on this server");
        }
        String endpoint = requireHttpsUrl(request.endpoint());
        User user = userRepository.getReferenceById(userId);

        subscriptionRepository.findByEndpoint(endpoint).ifPresentOrElse(
                existing -> existing.reassign(user, request.keys().p256dh(), request.keys().auth()),
                () -> subscriptionRepository.save(
                        new PushSubscription(user, endpoint, request.keys().p256dh(), request.keys().auth())));
    }

    @Override
    @Transactional
    public void unsubscribe(Long userId, String endpoint) {
        // only remove the row if it belongs to the caller; unknown endpoints are simply ignored
        subscriptionRepository.findByEndpoint(endpoint)
                .filter(sub -> sub.getUser().getId().equals(userId))
                .ifPresent(subscriptionRepository::delete);
    }

    /** The server will POST to this URL later, so only accept a real https URL. */
    private static String requireHttpsUrl(String endpoint) {
        try {
            URI uri = URI.create(endpoint.trim());
            if ("https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null) {
                return uri.toString();
            }
        } catch (IllegalArgumentException ignored) {
            // falls through to the error below
        }
        throw new BusinessRuleException("endpoint must be an https URL");
    }
}
