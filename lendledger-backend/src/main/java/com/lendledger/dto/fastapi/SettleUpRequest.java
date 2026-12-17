package com.lendledger.dto.fastapi;

import java.math.BigDecimal;
import java.util.List;

/**
 * What the Java backend sends to the Python service's POST /settle-up:
 * the raw ledger of one group. Field names match the pydantic models in
 * {@code lendledger-fastapi/app/models.py}.
 */
public record SettleUpRequest(
        List<Member> members,
        List<Expense> expenses,
        List<Settlement> settlements
) {

    public record Member(Long userId, String name) {
    }

    public record Share(Long userId, BigDecimal amount) {
    }

    public record Expense(Long id, Long paidByUserId, BigDecimal amount, List<Share> shares) {
    }

    public record Settlement(Long fromUserId, Long toUserId, BigDecimal amount) {
    }
}
