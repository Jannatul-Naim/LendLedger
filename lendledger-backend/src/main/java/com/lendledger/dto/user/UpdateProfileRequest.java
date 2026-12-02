package com.lendledger.dto.user;

import com.lendledger.dto.common.ValidationPatterns;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of PUT /api/users/me. (The email is the login name, so it is not editable here.)
 */
public record UpdateProfileRequest(

        @NotBlank(message = "Full name is required")
        @Size(max = 100, message = "Full name must be at most 100 characters")
        String fullName,

        @Pattern(regexp = ValidationPatterns.OPTIONAL_PHONE, message = ValidationPatterns.PHONE_MESSAGE)
        String phone
) {
}
