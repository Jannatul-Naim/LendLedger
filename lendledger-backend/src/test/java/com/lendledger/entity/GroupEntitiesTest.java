package com.lendledger.entity;

import com.lendledger.TestData;
import com.lendledger.enums.SplitType;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.DuplicateResourceException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.lendledger.TestData.DAY;
import static com.lendledger.TestData.share;
import static com.lendledger.TestData.taka;
import static com.lendledger.TestData.user;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The rules that the group entities protect themselves (encapsulation).
 */
class GroupEntitiesTest {

    private final User rahim = user("Rahim", TestData.RAHIM);
    private final User karim = user("Karim", TestData.KARIM);

    @Test
    void theCreatorIsOwnerAndFirstMember() {
        ExpenseGroup group = new ExpenseGroup(rahim, "  Flat  ", null);
        assertEquals("Flat", group.getName());
        assertTrue(group.isOwnedBy(TestData.RAHIM));
        assertTrue(group.isMember(TestData.RAHIM));
        assertEquals(1, group.getMembers().size());
    }

    @Test
    void membersCannotBeAddedTwiceAndTheOwnerCannotLeave() {
        ExpenseGroup group = new ExpenseGroup(rahim, "Flat", null);
        group.addMember(karim);

        assertThrows(DuplicateResourceException.class, () -> group.addMember(karim));
        assertThrows(BusinessRuleException.class, () -> group.removeMember(TestData.RAHIM));

        group.removeMember(TestData.KARIM);
        assertFalse(group.isMember(TestData.KARIM));
    }

    @Test
    void membersListIsReadOnly() {
        ExpenseGroup group = new ExpenseGroup(rahim, "Flat", null);
        assertThrows(UnsupportedOperationException.class, () -> group.getMembers().clear());
    }

    @Test
    void expenseSharesMustAddUpToTheAmount() {
        ExpenseGroup group = new ExpenseGroup(rahim, "Flat", null);
        List<GroupExpense.ShareDraft> wrong = List.of(share(rahim, "300"), share(karim, "300"));

        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () -> new GroupExpense(group, rahim,
                rahim, "Rice", taka("500"), DAY, SplitType.EXACT, null, wrong));
        assertTrue(ex.getMessage().contains("must add up"));
    }

    @Test
    void expenseCanBeDeletedByItsCreatorOrTheOwner() {
        ExpenseGroup group = new ExpenseGroup(rahim, "Flat", null);
        group.addMember(karim);
        User nusrat = user("Nusrat", 4L);
        group.addMember(nusrat);

        GroupExpense expense = new GroupExpense(group, karim, karim, "Rice", taka("500"), DAY, SplitType.EQUAL,
                null, List.of(share(rahim, "250"), share(karim, "250")));

        assertTrue(expense.canBeDeletedBy(TestData.KARIM));    // creator
        assertTrue(expense.canBeDeletedBy(TestData.RAHIM));    // group owner
        assertFalse(expense.canBeDeletedBy(4L));               // another member
        assertEquals(2, expense.getShares().size());
    }

    @Test
    void nobodyCanPayHimself() {
        ExpenseGroup group = new ExpenseGroup(rahim, "Flat", null);
        assertThrows(BusinessRuleException.class,
                () -> new GroupSettlement(group, rahim, rahim, rahim, taka("100"), DAY, null));
        assertThrows(BusinessRuleException.class,
                () -> new GroupSettlement(group, karim, rahim, rahim, taka("0"), DAY, null));
    }
}
