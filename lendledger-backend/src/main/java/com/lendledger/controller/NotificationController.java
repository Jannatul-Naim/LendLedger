package com.lendledger.controller;

import com.lendledger.dto.common.CountResponse;
import com.lendledger.dto.common.PageResponse;
import com.lendledger.dto.notification.NotificationResponse;
import com.lendledger.security.UserPrincipal;
import com.lendledger.service.NotificationService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * The bell icon. New notifications also arrive live on the WebSocket queue
 * /user/queue/notifications - these endpoints are for the list and the counter.
 * <pre>
 * GET /api/notifications?page=&amp;size=     newest first
 * GET /api/notifications/unread-count
 * PUT /api/notifications/{id}/read
 * PUT /api/notifications/read-all
 * </pre>
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public PageResponse<NotificationResponse> list(@AuthenticationPrincipal UserPrincipal principal,
                                                   @PageableDefault(size = 20) Pageable pageable) {
        return notificationService.list(principal.getId(), pageable);
    }

    @GetMapping("/unread-count")
    public CountResponse unreadCount(@AuthenticationPrincipal UserPrincipal principal) {
        return new CountResponse(notificationService.unreadCount(principal.getId()));
    }

    @PutMapping("/{id}/read")
    public NotificationResponse markRead(@AuthenticationPrincipal UserPrincipal principal, @PathVariable Long id) {
        return notificationService.markRead(principal.getId(), id);
    }

    @PutMapping("/read-all")
    public CountResponse markAllRead(@AuthenticationPrincipal UserPrincipal principal) {
        return new CountResponse(notificationService.markAllRead(principal.getId()));
    }
}
