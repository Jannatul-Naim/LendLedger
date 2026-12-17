package com.lendledger.dto.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/chats/{userId}/messages.
 */
public record ChatMessageRequest(

        @NotBlank(message = "Message cannot be empty")
        @Size(max = 1000, message = "Message must be at most 1000 characters")
        String content
) {
}
