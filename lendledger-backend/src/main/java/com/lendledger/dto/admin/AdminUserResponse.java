package com.lendledger.dto.admin;

import com.lendledger.enums.Role;

import java.time.LocalDateTime;

/**
 * One row of the admin user list (no password, of course).
 */
public record AdminUserResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        Role role,
        LocalDateTime createdAt,
        long transactionCount,
        long contactCount,
        long groupCount
) {
}
