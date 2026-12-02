package com.lendledger.dto.contact;

import java.time.LocalDateTime;

/**
 * What the API shows about a contact.
 * {@code linked} is true when the contact is a registered LendLedger user.
 */
public record ContactResponse(
        Long id,
        String name,
        String phone,
        String email,
        String note,
        boolean linked,
        Long linkedUserId,
        String linkedUserName,
        LocalDateTime createdAt
) {
}
