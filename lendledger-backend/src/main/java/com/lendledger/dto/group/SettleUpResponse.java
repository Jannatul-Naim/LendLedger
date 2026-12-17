package com.lendledger.dto.group;

import java.math.BigDecimal;
import java.util.List;

/**
 * Answer of the Python service's POST /settle-up, passed on to the frontend as it is.
 *
 * @param transfers the fewest payments that make every balance zero
 */
public record SettleUpResponse(
        BigDecimal totalExpenses,
        List<MemberBalance> balances,
        List<Transfer> transfers
) {

    /** Balance of one person, as calculated by the Python service. */
    public record MemberBalance(Long userId, String name, BigDecimal paid, BigDecimal share,
                                BigDecimal settlementsSent, BigDecimal settlementsReceived, BigDecimal net) {
    }

    /** One suggested payment: "fromName pays toName amount". */
    public record Transfer(Long fromUserId, String fromName, Long toUserId, String toName, BigDecimal amount) {
    }
}
