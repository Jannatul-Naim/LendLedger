package com.lendledger.service;

import com.lendledger.dto.chat.ChatMessageResponse;
import com.lendledger.dto.chat.ChatPartnerResponse;
import com.lendledger.dto.common.PageResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * One-to-one chat. Two users may chat only if one of them has the other
 * as a LINKED contact (so strangers cannot message each other).
 */
public interface ChatService {

    /** Everyone I can chat with, most recent conversation first. */
    List<ChatPartnerResponse> conversations(Long userId);

    /** Messages with one partner, newest first (the page is reversed by the frontend). */
    PageResponse<ChatMessageResponse> messages(Long userId, Long partnerId, Pageable pageable);

    ChatMessageResponse send(Long userId, Long partnerId, String content);

    /** Mark everything the partner sent me as read. @return how many messages changed */
    int markRead(Long userId, Long partnerId);

    long unreadCount(Long userId);
}
