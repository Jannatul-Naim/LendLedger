package com.lendledger.event;

import com.lendledger.config.WebSocketConfig;
import com.lendledger.dto.chat.ChatMessageResponse;
import com.lendledger.dto.push.PushPayload;
import com.lendledger.entity.ChatMessage;
import com.lendledger.mapper.ChatMapper;
import com.lendledger.repository.ChatMessageRepository;
import com.lendledger.service.notifier.WebPushSender;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * OBSERVER for chat: after a message is saved, deliver it in real time.
 * <ul>
 *   <li>WebSocket to the recipient (and to the sender's other open tabs),</li>
 *   <li>browser push to the recipient (shown when LendLedger is not open).</li>
 * </ul>
 * Chat messages are NOT stored as notifications - the chat page has its own unread counter.
 */
@Component
public class ChatEventListener {

    private static final int PREVIEW_LENGTH = 80;

    private final ChatMessageRepository chatMessageRepository;
    private final ChatMapper chatMapper;
    private final SimpMessagingTemplate messagingTemplate;
    private final WebPushSender webPushSender;

    public ChatEventListener(ChatMessageRepository chatMessageRepository, ChatMapper chatMapper,
                             SimpMessagingTemplate messagingTemplate, WebPushSender webPushSender) {
        this.chatMessageRepository = chatMessageRepository;
        this.chatMapper = chatMapper;
        this.messagingTemplate = messagingTemplate;
        this.webPushSender = webPushSender;
    }

    @TransactionalEventListener(fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void onMessageSent(ChatMessageSentEvent event) {
        ChatMessage message = chatMessageRepository.findById(event.messageId()).orElse(null);
        if (message == null) return;

        ChatMessageResponse dto = chatMapper.toResponse(message);
        messagingTemplate.convertAndSendToUser(message.getRecipient().getEmail(), WebSocketConfig.CHAT_QUEUE, dto);
        messagingTemplate.convertAndSendToUser(message.getSender().getEmail(), WebSocketConfig.CHAT_QUEUE, dto);

        String preview = message.getContent().length() > PREVIEW_LENGTH
                ? message.getContent().substring(0, PREVIEW_LENGTH) + "..."
                : message.getContent();
        webPushSender.sendToUser(message.getRecipient().getId(), new PushPayload(
                "New message from " + message.getSender().getFullName(), preview,
                "/chat/" + message.getSender().getId(), "chat-" + message.getSender().getId()));
    }
}
