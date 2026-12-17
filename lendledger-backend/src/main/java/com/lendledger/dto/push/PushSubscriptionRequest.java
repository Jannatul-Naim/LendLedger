package com.lendledger.dto.push;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/push/subscribe. It has exactly the shape of the browser's
 * {@code PushSubscription.toJSON()}, so the frontend can send it unchanged:
 * <pre>{ "endpoint": "https://...", "keys": { "p256dh": "...", "auth": "..." } }</pre>
 */
public record PushSubscriptionRequest(

        @NotBlank(message = "endpoint is required")
        @Size(max = 500, message = "endpoint is too long")
        String endpoint,

        @NotNull(message = "keys are required")
        @Valid
        Keys keys
) {

    public record Keys(
            @NotBlank(message = "p256dh key is required") @Size(max = 255) String p256dh,
            @NotBlank(message = "auth key is required") @Size(max = 100) String auth
    ) {
    }
}
