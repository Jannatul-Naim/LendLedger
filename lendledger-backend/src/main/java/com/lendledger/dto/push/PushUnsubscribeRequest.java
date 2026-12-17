package com.lendledger.dto.push;

import jakarta.validation.constraints.NotBlank;

/**
 * Body of POST /api/push/unsubscribe.
 */
public record PushUnsubscribeRequest(@NotBlank(message = "endpoint is required") String endpoint) {
}
