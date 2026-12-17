package com.lendledger.dto.chat;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

/**
 * One entry of the conversation list: a linked user I can chat with,
 * the latest message (if any) and how many of their messages I have not read.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChatPartnerResponse(
        Long userId,
        String fullName,
        String profilePhotoUrl,
        String lastMessage,
        LocalDateTime lastMessageAt,
        Boolean lastMessageMine,
        long unreadCount
) {
}
