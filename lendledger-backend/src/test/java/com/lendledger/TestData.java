package com.lendledger;

import com.lendledger.entity.ExpenseGroup;
import com.lendledger.entity.GroupExpense;
import com.lendledger.entity.GroupExpense.ShareDraft;
import com.lendledger.entity.GroupSettlement;
import com.lendledger.entity.User;
import com.lendledger.enums.Role;
import com.lendledger.enums.SplitType;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Small helpers that build entities for the Update 3 tests.
 * Ids are normally set by the database, so we set them with reflection here.
 */
public final class TestData {

    public static final Long RAHIM = 2L;
    public static final Long KARIM = 3L;
    public static final Long TANVIR = 5L;
    public static final LocalDate DAY = LocalDate.of(2026, 11, 20);

    private TestData() {
    }

    public static User user(String name, Long id) {
        User u = new User(name, name.toLowerCase() + "@test.com", null, "hash", Role.USER);
        return withId(u, id);
    }

    public static <T> T withId(T entity, Long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }

    public static BigDecimal taka(String amount) {
        return new BigDecimal(amount);
    }

    public static ShareDraft share(User user, String amount) {
        return new ShareDraft(user, taka(amount), null);
    }

    /**
     * The "Cox's Bazar Trip" from the sample data:
     * <pre>
     * Hotel  9000 paid by Rahim,  EQUAL       3000 / 3000 / 3000
     * Dinner 2400 paid by Karim,  EXACT       1000 /  600 /  800
     * Bus    3000 paid by Tanvir, PERCENTAGE  1200 /  900 /  900  (40/30/30 %)
     * Tanvir paid Rahim 1000 back.
     * Expected net: Rahim +2800, Karim -2100, Tanvir -700
     * </pre>
     */
    public static final class Trip {
        public final User rahim = user("Rahim", RAHIM);
        public final User karim = user("Karim", KARIM);
        public final User tanvir = user("Tanvir", TANVIR);
        public final ExpenseGroup group;
        public final List<GroupExpense> expenses;
        public final List<GroupSettlement> settlements;

        public Trip() {
            group = withId(new ExpenseGroup(rahim, "Cox's Bazar Trip", "3 days"), 10L);
            group.addMember(karim);
            group.addMember(tanvir);

            GroupExpense hotel = withId(new GroupExpense(group, rahim, rahim, "Hotel", taka("9000"), DAY,
                    SplitType.EQUAL, null,
                    List.of(share(rahim, "3000"), share(karim, "3000"), share(tanvir, "3000"))), 100L);
            GroupExpense dinner = withId(new GroupExpense(group, karim, karim, "Dinner", taka("2400"), DAY,
                    SplitType.EXACT, null,
                    List.of(share(rahim, "1000"), share(karim, "600"), share(tanvir, "800"))), 101L);
            GroupExpense bus = withId(new GroupExpense(group, tanvir, tanvir, "Bus", taka("3000"), DAY,
                    SplitType.PERCENTAGE, null,
                    List.of(share(rahim, "1200"), share(karim, "900"), share(tanvir, "900"))), 102L);
            expenses = List.of(hotel, dinner, bus);

            settlements = List.of(withId(new GroupSettlement(group, tanvir, rahim, tanvir, taka("1000"), DAY,
                    "bKash later"), 200L));
        }
    }
}
