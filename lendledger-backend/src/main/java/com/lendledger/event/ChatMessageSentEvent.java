package com.lendledger.event;

/**
 * A chat message was saved. {@link ChatEventListener} delivers it in real time.
 */
public record ChatMessageSentEvent(Long messageId) {
}
