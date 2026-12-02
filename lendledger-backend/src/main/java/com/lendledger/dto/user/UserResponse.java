package com.lendledger.dto.user;

import com.lendledger.enums.Role;

import java.time.LocalDateTime;

/**
 * What the API shows about a user. Note: NO password field - entities are never
 * sent to the client directly, only DTOs like this one.
 */
public record UserResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        Role role,
        String profilePhotoUrl,
        LocalDateTime createdAt
) {
}
