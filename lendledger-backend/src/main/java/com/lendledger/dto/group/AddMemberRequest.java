package com.lendledger.dto.group;

import jakarta.validation.constraints.NotNull;

/**
 * Body of POST /api/groups/{id}/members.
 */
public record AddMemberRequest(

        @NotNull(message = "User is required")
        Long userId
) {
}
