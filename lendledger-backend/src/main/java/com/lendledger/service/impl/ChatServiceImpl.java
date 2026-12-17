package com.lendledger.service.impl;

import com.lendledger.dto.chat.ChatMessageResponse;
import com.lendledger.dto.chat.ChatPartnerResponse;
import com.lendledger.dto.common.PageResponse;
import com.lendledger.entity.ChatMessage;
import com.lendledger.entity.User;
import com.lendledger.event.ChatMessageSentEvent;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.ForbiddenException;
import com.lendledger.exception.ResourceNotFoundException;
import com.lendledger.mapper.ChatMapper;
import com.lendledger.repository.ChatMessageRepository;
import com.lendledger.repository.ContactRepository;
import com.lendledger.repository.UserRepository;
import com.lendledger.service.ChatService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Chat logic. Saving a message publishes {@link ChatMessageSentEvent};
 * {@code ChatEventListener} then delivers it over WebSocket and browser push.
 */
@Service
public class ChatServiceImpl implements ChatService {

    private static final Sort NEWEST_FIRST = Sort.by(Sort.Direction.DESC, "createdAt", "id");

    private final ChatMessageRepository chatMessageRepository;
    private final ContactRepository contactRepository;
    private final UserRepository userRepository;
    private final ChatMapper chatMapper;
    private final ApplicationEventPublisher eventPublisher;

    public ChatServiceImpl(ChatMessageRepository chatMessageRepository, ContactRepository contactRepository,
                           UserRepository userRepository, ChatMapper chatMapper,
                           ApplicationEventPublisher eventPublisher) {
        this.chatMessageRepository = chatMessageRepository;
        this.contactRepository = contactRepository;
        this.userRepository = userRepository;
        this.chatMapper = chatMapper;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ChatPartnerResponse> conversations(Long userId) {
        // partners = people in my book + people who have me in their book (no duplicates, not myself)
        Map<Long, User> partners = new LinkedHashMap<>();
        for (User u : contactRepository.findLinkedUsersOf(userId)) partners.putIfAbsent(u.getId(), u);
        for (User u : contactRepository.findOwnersLinkedTo(userId)) partners.putIfAbsent(u.getId(), u);
        partners.remove(userId);

        List<ChatPartnerResponse> result = new ArrayList<>();
        for (User partner : partners.values()) {
            ChatMessage last = chatMessageRepository
                    .findConversation(userId, partner.getId(), PageRequest.of(0, 1, NEWEST_FIRST))
                    .stream().findFirst().orElse(null);
            long unread = chatMessageRepository.countBySenderIdAndRecipientIdAndReadAtIsNull(partner.getId(), userId);

            result.add(new ChatPartnerResponse(
                    partner.getId(),
                    partner.getFullName(),
                    partner.getProfilePhotoUrl(),
                    last == null ? null : last.getContent(),
                    last == null ? null : last.getCreatedAt(),
                    last == null ? null : last.getSender().getId().equals(userId),
                    unread));
        }

        // latest conversation first; people I never wrote to come last, by name
        result.sort(Comparator
                .comparing(ChatPartnerResponse::lastMessageAt, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(ChatPartnerResponse::fullName, String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ChatMessageResponse> messages(Long userId, Long partnerId, Pageable pageable) {
        requireChatAllowed(userId, partnerId);
        Pageable page = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), NEWEST_FIRST);
        return PageResponse.from(chatMessageRepository.findConversation(userId, partnerId, page),
                chatMapper::toResponse);
    }

    @Override
    @Transactional
    public ChatMessageResponse send(Long userId, Long partnerId, String content) {
        User partner = requireChatAllowed(userId, partnerId);
        String text = content == null ? "" : content.trim();
        if (text.isEmpty()) {
            throw new BusinessRuleException("Message cannot be empty");
        }

        User me = userRepository.getReferenceById(userId);
        ChatMessage saved = chatMessageRepository.save(new ChatMessage(me, partner, text));
        eventPublisher.publishEvent(new ChatMessageSentEvent(saved.getId()));   // Observer
        return chatMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public int markRead(Long userId, Long partnerId) {
        requireChatAllowed(userId, partnerId);
        return chatMessageRepository.markConversationRead(partnerId, userId, LocalDateTime.now());
    }

    @Override
    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return chatMessageRepository.countByRecipientIdAndReadAtIsNull(userId);
    }

    /**
     * 403 if we are not linked contacts. (Checked before loading the user, so the
     * answer does not reveal whether some user id exists.)
     */
    private User requireChatAllowed(Long userId, Long partnerId) {
        if (userId.equals(partnerId)) {
            throw new BusinessRuleException("You cannot chat with yourself");
        }
        if (!contactRepository.areLinked(userId, partnerId)) {
            throw new ForbiddenException("You can only chat with people who are linked contacts");
        }
        return userRepository.findById(partnerId)
                .orElseThrow(() -> new ResourceNotFoundException("User", partnerId));
    }
}
