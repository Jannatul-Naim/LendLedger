package com.lendledger.repository;

import com.lendledger.entity.ChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

/**
 * Chat messages. A "conversation" is every message between user A and user B,
 * in either direction.
 */
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    /** Messages between two users, newest first (use page 0, size 1 for the latest message). */
    @Query("select m from ChatMessage m where "
            + "(m.sender.id = :userA and m.recipient.id = :userB) or "
            + "(m.sender.id = :userB and m.recipient.id = :userA)")
    Page<ChatMessage> findConversation(@Param("userA") Long userA, @Param("userB") Long userB, Pageable pageable);

    /** Unread messages that {@code senderId} sent to {@code recipientId}. */
    long countBySenderIdAndRecipientIdAndReadAtIsNull(Long senderId, Long recipientId);

    /** All unread messages for one user (for the badge in the menu). */
    long countByRecipientIdAndReadAtIsNull(Long recipientId);

    @Modifying
    @Query("update ChatMessage m set m.readAt = :now "
            + "where m.sender.id = :senderId and m.recipient.id = :recipientId and m.readAt is null")
    int markConversationRead(@Param("senderId") Long senderId, @Param("recipientId") Long recipientId,
                             @Param("now") LocalDateTime now);
}
