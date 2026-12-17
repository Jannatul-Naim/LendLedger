package com.lendledger.event;

/**
 * A user was added to a group (also published for every member chosen when a group is created).
 *
 * @param addedById the user who added him
 */
public record GroupMemberAddedEvent(Long groupId, Long userId, Long addedById) {
}
