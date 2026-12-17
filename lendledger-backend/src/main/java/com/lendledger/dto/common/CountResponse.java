package com.lendledger.dto.common;

/**
 * {"count": 3} - used for unread notification / chat badges.
 */
public record CountResponse(long count) {
}
