package com.lendledger.dto.contact;

import com.lendledger.dto.common.ValidationPatterns;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/contacts and PUT /api/contacts/{id}.
 * If phone or email matches a registered user, the contact is linked to that user automatically.
 */
public record ContactRequest(

        @NotBlank(message = "Name is required")
        @Size(max = 100, message = "Name must be at most 100 characters")
        String name,

        @Pattern(regexp = ValidationPatterns.OPTIONAL_PHONE, message = ValidationPatterns.PHONE_MESSAGE)
        String phone,

        @Email(message = "Email is not valid")
        @Size(max = 150, message = "Email must be at most 150 characters")
        String email,

        @Size(max = 500, message = "Note must be at most 500 characters")
        String note
) {
}
