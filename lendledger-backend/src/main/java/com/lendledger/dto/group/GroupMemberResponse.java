package com.lendledger.dto.group;

import java.time.LocalDateTime;

/**
 * A member of a group (or a user who could be added).
 *
 * @param joinedAt null for a candidate who is not a member yet
 */
public record GroupMemberResponse(
        Long userId,
        String fullName,
        String email,
        String profilePhotoUrl,
        boolean owner,
        LocalDateTime joinedAt
) {
}
