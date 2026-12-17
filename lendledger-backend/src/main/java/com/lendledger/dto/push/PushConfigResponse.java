package com.lendledger.dto.push;

/**
 * GET /api/push/public-key - the VAPID public key the browser needs to subscribe.
 */
public record PushConfigResponse(boolean enabled, String publicKey) {
}
