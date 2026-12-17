package com.lendledger.dto.group;

import java.math.BigDecimal;

/**
 * The balance of one person in a group.
 * <pre>net = paid - share + settlementsSent - settlementsReceived</pre>
 * net &gt; 0: the group owes them; net &lt; 0: they owe the group.
 * The same field names are used by the Python settle-up service.
 *
 * @param member false for someone who has left the group but still appears in old expenses
 */
public record MemberBalanceResponse(
        Long userId,
        String name,
        BigDecimal paid,
        BigDecimal share,
        BigDecimal settlementsSent,
        BigDecimal settlementsReceived,
        BigDecimal net,
        boolean member
) {
}
