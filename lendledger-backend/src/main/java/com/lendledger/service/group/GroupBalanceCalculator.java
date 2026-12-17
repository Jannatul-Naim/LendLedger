package com.lendledger.service.group;

import com.lendledger.entity.ExpenseShare;
import com.lendledger.entity.GroupExpense;
import com.lendledger.entity.GroupSettlement;
import com.lendledger.entity.User;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Works out who owes what inside a group. Plain Java (no Spring, no database),
 * so it is easy to unit test.
 * <pre>
 *   net = paid - share + settlementsSent - settlementsReceived
 *   net &gt; 0  the group owes this person money
 *   net &lt; 0  this person owes the group money
 * </pre>
 * The nets of all people always add up to zero.
 * <p>
 * The Java backend uses these balances for its business rules (e.g. "you cannot leave
 * the group while you owe money"). The Python service computes the same numbers plus
 * the shortest list of payments ("settle up").
 */
public final class GroupBalanceCalculator {

    /** The balance of one person. {@code member} is false for someone who has left the group. */
    public record Balance(User user, BigDecimal paid, BigDecimal share, BigDecimal settlementsSent,
                          BigDecimal settlementsReceived, boolean member) {

        public BigDecimal net() {
            return paid.subtract(share).add(settlementsSent).subtract(settlementsReceived);
        }

        public boolean isSettled() {
            return net().signum() == 0;
        }
    }

    private GroupBalanceCalculator() {
    }

    /**
     * @param members     current members, in the order they should be shown
     * @param expenses    all expenses of the group (with their shares)
     * @param settlements all settlements of the group
     * @return one balance per current member, then one per former member who still appears in the ledger
     */
    public static List<Balance> calculate(List<User> members, List<GroupExpense> expenses,
                                          List<GroupSettlement> settlements) {
        Map<Long, Row> rows = new LinkedHashMap<>();
        for (User member : members) {
            rows.put(member.getId(), new Row(member, true));
        }

        for (GroupExpense expense : expenses) {
            Row payer = row(rows, expense.getPaidBy());
            payer.paid = payer.paid.add(expense.getAmount());
            for (ExpenseShare share : expense.getShares()) {
                Row r = row(rows, share.getUser());
                r.share = r.share.add(share.getAmount());
            }
        }
        for (GroupSettlement s : settlements) {
            Row from = row(rows, s.getFromUser());
            from.sent = from.sent.add(s.getAmount());
            Row to = row(rows, s.getToUser());
            to.received = to.received.add(s.getAmount());
        }

        // current members first (join order), then former members by name
        List<Balance> current = new ArrayList<>();
        List<Balance> former = new ArrayList<>();
        for (Row r : rows.values()) {
            Balance b = new Balance(r.user, r.paid, r.share, r.sent, r.received, r.member);
            (r.member ? current : former).add(b);
        }
        former.sort(Comparator.comparing(b -> b.user().getFullName(), String.CASE_INSENSITIVE_ORDER));
        current.addAll(former);
        return current;
    }

    /** Sum of all expense amounts. */
    public static BigDecimal totalExpenses(List<GroupExpense> expenses) {
        return expenses.stream().map(GroupExpense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** The balance of one user, or zero if he has nothing in this group. */
    public static BigDecimal netOf(List<Balance> balances, Long userId) {
        return balances.stream()
                .filter(b -> b.user().getId().equals(userId))
                .map(Balance::net)
                .findFirst()
                .orElse(BigDecimal.ZERO);
    }

    private static Row row(Map<Long, Row> rows, User user) {
        return rows.computeIfAbsent(user.getId(), id -> new Row(user, false));
    }

    /** Mutable helper used only while adding up. */
    private static final class Row {
        private final User user;
        private final boolean member;
        private BigDecimal paid = BigDecimal.ZERO;
        private BigDecimal share = BigDecimal.ZERO;
        private BigDecimal sent = BigDecimal.ZERO;
        private BigDecimal received = BigDecimal.ZERO;

        private Row(User user, boolean member) {
            this.user = user;
            this.member = member;
        }
    }
}
