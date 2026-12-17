package com.lendledger.dto.group;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Body of POST /api/groups. The creator becomes the owner and first member;
 * {@code memberIds} are other users (they must be linked contacts of the creator).
 */
public record CreateGroupRequest(

        @NotBlank(message = "Group name is required")
        @Size(max = 100, message = "Group name must be at most 100 characters")
        String name,

        @Size(max = 500, message = "Description must be at most 500 characters")
        String description,

        @Size(max = 50, message = "A group can have at most 50 members")
        List<@NotNull Long> memberIds
) {
}
