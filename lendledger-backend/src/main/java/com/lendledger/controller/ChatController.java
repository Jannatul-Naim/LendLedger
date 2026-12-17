package com.lendledger.controller;

import com.lendledger.dto.chat.ChatMessageRequest;
import com.lendledger.dto.chat.ChatMessageResponse;
import com.lendledger.dto.chat.ChatPartnerResponse;
import com.lendledger.dto.common.CountResponse;
import com.lendledger.dto.common.PageResponse;
import com.lendledger.security.UserPrincipal;
import com.lendledger.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Chat between linked users. Messages are SENT with REST (so validation and
 * security work like everywhere else) and DELIVERED live on /user/queue/chat.
 * <pre>
 * GET  /api/chats                        conversation list
 * GET  /api/chats/unread-count
 * GET  /api/chats/{userId}/messages      newest first, paged
 * POST /api/chats/{userId}/messages      { content }
 * PUT  /api/chats/{userId}/read
 * </pre>
 */
@RestController
@RequestMapping("/api/chats")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping
    public List<ChatPartnerResponse> conversations(@AuthenticationPrincipal UserPrincipal principal) {
        return chatService.conversations(principal.getId());
    }

    @GetMapping("/unread-count")
    public CountResponse unreadCount(@AuthenticationPrincipal UserPrincipal principal) {
        return new CountResponse(chatService.unreadCount(principal.getId()));
    }

    @GetMapping("/{userId}/messages")
    public PageResponse<ChatMessageResponse> messages(@AuthenticationPrincipal UserPrincipal principal,
                                                      @PathVariable Long userId,
                                                      @PageableDefault(size = 30) Pageable pageable) {
        return chatService.messages(principal.getId(), userId, pageable);
    }

    @PostMapping("/{userId}/messages")
    public ResponseEntity<ChatMessageResponse> send(@AuthenticationPrincipal UserPrincipal principal,
                                                    @PathVariable Long userId,
                                                    @Valid @RequestBody ChatMessageRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(chatService.send(principal.getId(), userId, request.content()));
    }

    @PutMapping("/{userId}/read")
    public CountResponse markRead(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long userId) {
        return new CountResponse(chatService.markRead(principal.getId(), userId));
    }
}
