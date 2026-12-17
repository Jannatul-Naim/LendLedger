package com.lendledger.event;

/**
 * Someone recorded a payment inside a group ("A paid B back").
 */
public record GroupSettlementAddedEvent(Long settlementId) {
}
