package com.lendledger.controller;

import com.lendledger.dto.push.PushConfigResponse;
import com.lendledger.dto.push.PushSubscriptionRequest;
import com.lendledger.dto.push.PushUnsubscribeRequest;
import com.lendledger.security.UserPrincipal;
import com.lendledger.service.PushSubscriptionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Browser (Web Push) notifications.
 * <pre>
 * GET  /api/push/public-key    VAPID public key for pushManager.subscribe()
 * POST /api/push/subscribe     body = PushSubscription.toJSON() from the browser
 * POST /api/push/unsubscribe   { endpoint }
 * </pre>
 */
@RestController
@RequestMapping("/api/push")
public class PushController {

    private final PushSubscriptionService pushSubscriptionService;

    public PushController(PushSubscriptionService pushSubscriptionService) {
        this.pushSubscriptionService = pushSubscriptionService;
    }

    @GetMapping("/public-key")
    public PushConfigResponse publicKey() {
        return pushSubscriptionService.getConfig();
    }

    @PostMapping("/subscribe")
    public ResponseEntity<Void> subscribe(@AuthenticationPrincipal UserPrincipal principal,
                                          @Valid @RequestBody PushSubscriptionRequest request) {
        pushSubscriptionService.subscribe(principal.getId(), request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/unsubscribe")
    public ResponseEntity<Void> unsubscribe(@AuthenticationPrincipal UserPrincipal principal,
                                            @Valid @RequestBody PushUnsubscribeRequest request) {
        pushSubscriptionService.unsubscribe(principal.getId(), request.endpoint());
        return ResponseEntity.noContent().build();
    }
}
