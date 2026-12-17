package com.lendledger.service;

import com.lendledger.TestData;
import com.lendledger.TestData.Trip;
import com.lendledger.dto.group.CreateExpenseRequest;
import com.lendledger.dto.group.CreateSettlementRequest;
import com.lendledger.dto.group.ExpenseShareRequest;
import com.lendledger.dto.group.GroupExpenseResponse;
import com.lendledger.dto.group.GroupSettlementResponse;
import com.lendledger.entity.GroupExpense;
import com.lendledger.entity.GroupSettlement;
import com.lendledger.enums.SplitType;
import com.lendledger.event.GroupExpenseAddedEvent;
import com.lendledger.event.GroupSettlementAddedEvent;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.ForbiddenException;
import com.lendledger.mapper.GroupMapper;
import com.lendledger.repository.ExpenseGroupRepository;
import com.lendledger.repository.GroupExpenseRepository;
import com.lendledger.repository.GroupSettlementRepository;
import com.lendledger.service.group.GroupAccess;
import com.lendledger.service.impl.GroupExpenseServiceImpl;
import com.lendledger.service.split.EqualSplitStrategy;
import com.lendledger.service.split.ExactSplitStrategy;
import com.lendledger.service.split.PercentageSplitStrategy;
import com.lendledger.service.split.SharesSplitStrategy;
import com.lendledger.service.split.SplitStrategyResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static com.lendledger.TestData.DAY;
import static com.lendledger.TestData.KARIM;
import static com.lendledger.TestData.RAHIM;
import static com.lendledger.TestData.TANVIR;
import static com.lendledger.TestData.taka;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Adding expenses (with a real SplitStrategy) and settlements.
 */
@ExtendWith(MockitoExtension.class)
class GroupExpenseServiceImplTest {

    private static final Long GROUP_ID = 10L;

    @Mock private ExpenseGroupRepository groupRepository;
    @Mock private GroupExpenseRepository expenseRepository;
    @Mock private GroupSettlementRepository settlementRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    private GroupExpenseServiceImpl service;
    private Trip trip;

    @BeforeEach
    void setUp() {
        SplitStrategyResolver resolver = new SplitStrategyResolver(List.of(new EqualSplitStrategy(),
                new ExactSplitStrategy(), new PercentageSplitStrategy(), new SharesSplitStrategy()));
        service = new GroupExpenseServiceImpl(expenseRepository, settlementRepository,
                new GroupAccess(groupRepository), resolver, new GroupMapper(), eventPublisher);
        trip = new Trip();
    }

    private void tripVisibleTo(Long userId) {
        when(groupRepository.findForMember(GROUP_ID, userId)).thenReturn(Optional.of(trip.group));
    }

    private static CreateExpenseRequest expense(Long paidBy, SplitType type, ExpenseShareRequest... shares) {
        return new CreateExpenseRequest("Fuel", taka("1000"), paidBy, DAY, type, List.of(shares), null);
    }

    private static ExpenseShareRequest part(Long userId, String value) {
        return new ExpenseShareRequest(userId, value == null ? null : new BigDecimal(value));
    }

    @Test
    void percentageExpenseIsSplitAndAnnounced() {
        tripVisibleTo(KARIM);
        when(expenseRepository.save(any(GroupExpense.class)))
                .thenAnswer(inv -> TestData.withId(inv.getArgument(0), 300L));

        GroupExpenseResponse response = service.addExpense(KARIM, GROUP_ID, expense(RAHIM, SplitType.PERCENTAGE,
                part(RAHIM, "50"), part(KARIM, "25"), part(TANVIR, "25")));

        assertEquals("Rahim", response.paidByName());
        assertEquals("Karim", response.createdByName());
        assertEquals(List.of(taka("500.00"), taka("250.00"), taka("250.00")),
                response.shares().stream().map(s -> s.amount()).toList());
        assertTrue(response.canDelete());
        verify(eventPublisher).publishEvent(new GroupExpenseAddedEvent(300L));
    }

    @Test
    void thePayerMustBeAMember() {
        tripVisibleTo(KARIM);
        assertThrows(BusinessRuleException.class, () -> service.addExpense(KARIM, GROUP_ID,
                expense(77L, SplitType.EQUAL, part(KARIM, null))));
        verify(expenseRepository, never()).save(any());
    }

    @Test
    void everyoneInTheSplitMustBeAMember() {
        tripVisibleTo(KARIM);
        assertThrows(BusinessRuleException.class, () -> service.addExpense(KARIM, GROUP_ID,
                expense(KARIM, SplitType.EQUAL, part(KARIM, null), part(77L, null))));
    }

    @Test
    void wrongExactAmountsAreRejected() {
        tripVisibleTo(KARIM);
        assertThrows(BusinessRuleException.class, () -> service.addExpense(KARIM, GROUP_ID,
                expense(KARIM, SplitType.EXACT, part(KARIM, "600"), part(RAHIM, "300"))));
    }

    @Test
    void onlyTheCreatorOrTheOwnerCanDeleteAnExpense() {
        tripVisibleTo(TANVIR);
        GroupExpense hotel = trip.expenses.get(0);   // added by Rahim (the owner)
        when(expenseRepository.findInGroup(100L, GROUP_ID)).thenReturn(Optional.of(hotel));

        assertThrows(ForbiddenException.class, () -> service.deleteExpense(TANVIR, GROUP_ID, 100L));
        verify(expenseRepository, never()).delete(any(GroupExpense.class));
    }

    @Test
    void aSettlementIsRecordedByOneOfTheTwoPeople() {
        tripVisibleTo(KARIM);
        when(settlementRepository.save(any(GroupSettlement.class)))
                .thenAnswer(inv -> TestData.withId(inv.getArgument(0), 400L));

        GroupSettlementResponse response = service.addSettlement(KARIM, GROUP_ID,
                new CreateSettlementRequest(KARIM, RAHIM, taka("2100"), DAY, null));

        assertEquals("Karim", response.fromName());
        assertEquals("Rahim", response.toName());
        verify(eventPublisher).publishEvent(new GroupSettlementAddedEvent(400L));
    }

    @Test
    void nobodyCanRecordAPaymentBetweenTwoOtherPeople() {
        tripVisibleTo(RAHIM);
        assertThrows(ForbiddenException.class, () -> service.addSettlement(RAHIM, GROUP_ID,
                new CreateSettlementRequest(KARIM, TANVIR, taka("100"), DAY, null)));
    }

    @Test
    void canDeleteIsFalseForOtherMembers() {
        tripVisibleTo(TANVIR);
        when(expenseRepository.findByGroup(GROUP_ID)).thenReturn(trip.expenses);

        List<GroupExpenseResponse> list = service.expenses(TANVIR, GROUP_ID);

        assertFalse(list.get(0).canDelete());   // Hotel, added by Rahim
        assertTrue(list.get(2).canDelete());    // Bus, added by Tanvir
    }
}
