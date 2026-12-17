package com.lendledger.mapper;

import com.lendledger.dto.chat.ChatMessageResponse;
import com.lendledger.entity.ChatMessage;
import org.springframework.stereotype.Component;

/**
 * Converts ChatMessage entities into ChatMessageResponse DTOs.
 */
@Component
public class ChatMapper {

    public ChatMessageResponse toResponse(ChatMessage m) {
        return new ChatMessageResponse(m.getId(), m.getSender().getId(), m.getSender().getFullName(),
                m.getRecipient().getId(), m.getContent(), m.isRead(), m.getCreatedAt());
    }
}
