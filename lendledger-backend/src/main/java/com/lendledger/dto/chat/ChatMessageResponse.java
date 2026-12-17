package com.lendledger.dto.chat;

import java.time.LocalDateTime;

/**
 * One chat message (REST responses and the real-time "/user/queue/chat" messages).
 */
public record ChatMessageResponse(
        Long id,
        Long senderId,
        String senderName,
        Long recipientId,
        String content,
        boolean read,
        LocalDateTime createdAt
) {
}
