package com.lendledger.dto.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body of PUT /api/users/me/password.
 */
public record ChangePasswordRequest(

        @NotBlank(message = "Current password is required")
        String currentPassword,

        @NotBlank(message = "New password is required")
        @Size(min = 6, max = 64, message = "New password must be 6-64 characters")
        String newPassword,

        @NotBlank(message = "Please confirm the new password")
        String confirmNewPassword
) {
}
