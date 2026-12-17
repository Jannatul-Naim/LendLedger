package com.lendledger.service.impl;

import com.lendledger.dto.common.PageResponse;
import com.lendledger.dto.notification.NotificationResponse;
import com.lendledger.entity.Notification;
import com.lendledger.entity.User;
import com.lendledger.enums.NotificationType;
import com.lendledger.exception.ResourceNotFoundException;
import com.lendledger.mapper.NotificationMapper;
import com.lendledger.repository.NotificationRepository;
import com.lendledger.service.NotificationService;
import com.lendledger.service.notifier.Notifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 1) saves the notification (so it appears under the bell icon later),
 * 2) hands it to EVERY {@link Notifier} (Strategy pattern - WebSocket, browser push, ...).
 * One broken channel never stops the others.
 */
@Service
public class NotificationServiceImpl implements NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationServiceImpl.class);

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;
    private final List<Notifier> notifiers;

    /** Spring puts every bean that implements Notifier into this list. */
    public NotificationServiceImpl(NotificationRepository notificationRepository,
                                   NotificationMapper notificationMapper,
                                   List<Notifier> notifiers) {
        this.notificationRepository = notificationRepository;
        this.notificationMapper = notificationMapper;
        this.notifiers = notifiers;
    }

    @Override
    @Transactional
    public NotificationResponse notify(User recipient, NotificationType type, String title, String message,
                                       String link) {
        Notification saved = notificationRepository.save(new Notification(recipient, type, title, message, link));
        NotificationResponse response = notificationMapper.toResponse(saved);

        for (Notifier notifier : notifiers) {
            try {
                notifier.send(recipient, response);
            } catch (RuntimeException e) {
                log.warn("Notifier '{}' failed: {}", notifier.channelName(), e.getMessage());
            }
        }
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(Long userId, Pageable pageable) {
        Pageable newestFirst = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        return PageResponse.from(notificationRepository.findByRecipientId(userId, newestFirst),
                notificationMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notificationRepository.countByRecipientIdAndReadAtIsNull(userId);
    }

    @Override
    @Transactional
    public NotificationResponse markRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findByIdAndRecipientId(notificationId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification", notificationId));
        notification.markRead();
        return notificationMapper.toResponse(notification);
    }

    @Override
    @Transactional
    public int markAllRead(Long userId) {
        return notificationRepository.markAllRead(userId, LocalDateTime.now());
    }
}
