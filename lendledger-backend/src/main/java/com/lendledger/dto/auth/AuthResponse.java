package com.lendledger.dto.auth;

import com.lendledger.dto.user.UserResponse;

/**
 * Returned after a successful login or registration.
 * The frontend stores {@code token} and sends it as "Authorization: Bearer &lt;token&gt;".
 */
public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        UserResponse user
) {
    public static AuthResponse bearer(String token, long expiresInMs, UserResponse user) {
        return new AuthResponse(token, "Bearer", expiresInMs, user);
    }
}
