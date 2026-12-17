package com.lendledger.service.group;

import com.lendledger.TestData;
import com.lendledger.TestData.Trip;
import com.lendledger.entity.GroupExpense;
import com.lendledger.entity.User;
import com.lendledger.enums.SplitType;
import com.lendledger.service.group.GroupBalanceCalculator.Balance;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static com.lendledger.TestData.DAY;
import static com.lendledger.TestData.share;
import static com.lendledger.TestData.taka;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GroupBalanceCalculatorTest {

    private static void assertMoney(String expected, BigDecimal actual) {
        assertEquals(0, taka(expected).compareTo(actual), "expected " + expected + " but was " + actual);
    }

    @Test
    void coxsBazarTripBalances() {
        Trip trip = new Trip();
        List<Balance> balances = GroupBalanceCalculator.calculate(trip.group.getMemberUsers(), trip.expenses,
                trip.settlements);

        assertEquals(3, balances.size());
        Balance rahim = balances.get(0);
        assertMoney("9000", rahim.paid());
        assertMoney("5200", rahim.share());
        assertMoney("1000", rahim.settlementsReceived());
        assertMoney("2800", rahim.net());

        assertMoney("-2100", balances.get(1).net());   // Karim
        assertMoney("-700", balances.get(2).net());    // Tanvir
        assertMoney("1000", balances.get(2).settlementsSent());

        BigDecimal total = balances.stream().map(Balance::net).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertMoney("0", total);   // the nets always add up to zero
        assertMoney("14400", GroupBalanceCalculator.totalExpenses(trip.expenses));
    }

    @Test
    void netOfReturnsZeroForSomeoneWithoutEntries() {
        Trip trip = new Trip();
        List<Balance> balances = GroupBalanceCalculator.calculate(trip.group.getMemberUsers(), List.of(), List.of());
        assertTrue(balances.stream().allMatch(Balance::isSettled));
        assertMoney("0", GroupBalanceCalculator.netOf(balances, 99L));
    }

    @Test
    void formerMembersStillAppearAfterTheCurrentMembers() {
        Trip trip = new Trip();
        User nusrat = TestData.user("Nusrat", 4L);
        trip.group.addMember(nusrat);
        List<GroupExpense> expenses = new ArrayList<>(trip.expenses);
        expenses.add(new GroupExpense(trip.group, nusrat, nusrat, "Tea", taka("100"), DAY, SplitType.EQUAL, null,
                List.of(share(nusrat, "50"), share(trip.karim, "50"))));
        trip.group.removeMember(4L);   // she left (in real life only possible with a zero balance)

        List<Balance> balances = GroupBalanceCalculator.calculate(trip.group.getMemberUsers(), expenses,
                trip.settlements);

        assertEquals(4, balances.size());
        Balance last = balances.get(3);
        assertEquals("Nusrat", last.user().getFullName());
        assertFalse(last.member());
        assertMoney("50", last.net());
    }
}
