package com.lendledger.service;

import com.lendledger.TestData;
import com.lendledger.TestData.Trip;
import com.lendledger.dto.group.CreateGroupRequest;
import com.lendledger.dto.group.GroupDetailResponse;
import com.lendledger.dto.group.GroupMemberResponse;
import com.lendledger.entity.ExpenseGroup;
import com.lendledger.entity.User;
import com.lendledger.event.GroupMemberAddedEvent;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.ForbiddenException;
import com.lendledger.exception.ResourceNotFoundException;
import com.lendledger.mapper.GroupMapper;
import com.lendledger.repository.ContactRepository;
import com.lendledger.repository.ExpenseGroupRepository;
import com.lendledger.repository.GroupExpenseRepository;
import com.lendledger.repository.GroupSettlementRepository;
import com.lendledger.repository.UserRepository;
import com.lendledger.service.group.GroupAccess;
import com.lendledger.service.impl.GroupServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static com.lendledger.TestData.KARIM;
import static com.lendledger.TestData.RAHIM;
import static com.lendledger.TestData.TANVIR;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Group rules: membership (404), owner-only actions (403), linked contacts only,
 * and "balance must be zero" before leaving or deleting.
 */
@ExtendWith(MockitoExtension.class)
class GroupServiceImplTest {

    private static final Long GROUP_ID = 10L;

    @Mock private ExpenseGroupRepository groupRepository;
    @Mock private GroupExpenseRepository expenseRepository;
    @Mock private GroupSettlementRepository settlementRepository;
    @Mock private UserRepository userRepository;
    @Mock private ContactRepository contactRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    private GroupServiceImpl service;
    private Trip trip;

    @BeforeEach
    void setUp() {
        service = new GroupServiceImpl(groupRepository, expenseRepository, settlementRepository, userRepository,
                contactRepository, new GroupAccess(groupRepository), new GroupMapper(), eventPublisher);
        trip = new Trip();
    }

    /** Pretend the trip is in the database and {@code userId} is one of its members. */
    private void tripVisibleTo(Long userId) {
        when(groupRepository.findForMember(GROUP_ID, userId)).thenReturn(Optional.of(trip.group));
    }

    private void tripLedger() {
        when(expenseRepository.findByGroup(GROUP_ID)).thenReturn(trip.expenses);
        when(settlementRepository.findByGroup(GROUP_ID)).thenReturn(trip.settlements);
    }

    @Test
    void nonMemberGets404() {
        when(groupRepository.findForMember(GROUP_ID, 99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.get(99L, GROUP_ID));
    }

    @Test
    void detailShowsBalancesFromTheViewersSide() {
        tripVisibleTo(KARIM);
        tripLedger();

        GroupDetailResponse detail = service.get(KARIM, GROUP_ID);

        assertEquals(3, detail.members().size());
        assertEquals(0, new BigDecimal("-2100").compareTo(detail.myBalance()));
        assertEquals(0, new BigDecimal("14400").compareTo(detail.totalExpenses()));
        assertEquals(false, detail.owner());
    }

    @Test
    void createRejectsPeopleWhoAreNotLinkedContacts() {
        when(userRepository.findById(RAHIM)).thenReturn(Optional.of(trip.rahim));
        when(contactRepository.areLinked(RAHIM, 77L)).thenReturn(false);

        CreateGroupRequest request = new CreateGroupRequest("Flat", null, List.of(77L));
        assertThrows(BusinessRuleException.class, () -> service.create(RAHIM, request));
        verify(groupRepository, never()).save(any());
        verify(userRepository, never()).findById(77L);   // a stranger's id is never even loaded
    }

    @Test
    void createAddsLinkedMembersAndTellsThem() {
        when(userRepository.findById(RAHIM)).thenReturn(Optional.of(trip.rahim));
        when(contactRepository.areLinked(RAHIM, KARIM)).thenReturn(true);
        when(userRepository.findById(KARIM)).thenReturn(Optional.of(trip.karim));
        when(groupRepository.save(any(ExpenseGroup.class)))
                .thenAnswer(inv -> TestData.withId(inv.getArgument(0), GROUP_ID));

        // the creator and duplicates in the list are ignored
        GroupDetailResponse detail = service.create(RAHIM,
                new CreateGroupRequest("Flat", "Rent and bills", List.of(KARIM, KARIM, RAHIM)));

        assertEquals(2, detail.members().size());
        assertTrue(detail.owner());
        verify(eventPublisher).publishEvent(new GroupMemberAddedEvent(GROUP_ID, KARIM, RAHIM));
    }

    @Test
    void onlyTheOwnerCanAddMembers() {
        tripVisibleTo(KARIM);
        assertThrows(ForbiddenException.class, () -> service.addMember(KARIM, GROUP_ID, 4L));
        verify(contactRepository, never()).areLinked(anyLong(), anyLong());
    }

    @Test
    void candidatesAreLinkedContactsWhoAreNotMembers() {
        tripVisibleTo(RAHIM);
        User nusrat = TestData.user("Nusrat", 4L);
        when(contactRepository.findLinkedUsersOf(RAHIM)).thenReturn(List.of(trip.karim, nusrat));
        when(contactRepository.findOwnersLinkedTo(RAHIM)).thenReturn(List.of(trip.tanvir));

        List<GroupMemberResponse> candidates = service.candidates(RAHIM, GROUP_ID);

        assertEquals(1, candidates.size());
        assertEquals("Nusrat", candidates.get(0).fullName());
    }

    @Test
    void aMemberWhoOwesMoneyCannotLeave() {
        tripVisibleTo(KARIM);
        tripLedger();

        BusinessRuleException ex = assertThrows(BusinessRuleException.class,
                () -> service.removeMember(KARIM, GROUP_ID, KARIM));
        assertTrue(ex.getMessage().contains("2,100.00"), ex.getMessage());
        assertTrue(trip.group.isMember(KARIM));
    }

    @Test
    void aNormalMemberCannotRemoveSomeoneElse() {
        tripVisibleTo(KARIM);
        assertThrows(ForbiddenException.class, () -> service.removeMember(KARIM, GROUP_ID, TANVIR));
    }

    @Test
    void ownerCanRemoveASettledMember() {
        tripVisibleTo(RAHIM);
        when(expenseRepository.findByGroup(GROUP_ID)).thenReturn(List.of());
        when(settlementRepository.findByGroup(GROUP_ID)).thenReturn(List.of());

        service.removeMember(RAHIM, GROUP_ID, TANVIR);

        assertEquals(2, trip.group.getMembers().size());
    }

    @Test
    void unsettledGroupCannotBeDeleted() {
        tripVisibleTo(RAHIM);
        tripLedger();

        assertThrows(BusinessRuleException.class, () -> service.delete(RAHIM, GROUP_ID));
        verify(expenseRepository, never()).deleteByGroup(GROUP_ID);
        verify(groupRepository, never()).delete(any());
    }

    @Test
    void settledGroupIsDeletedWithEverythingInIt() {
        tripVisibleTo(RAHIM);
        when(expenseRepository.findByGroup(GROUP_ID)).thenReturn(List.of());
        when(settlementRepository.findByGroup(GROUP_ID)).thenReturn(List.of());

        service.delete(RAHIM, GROUP_ID);

        verify(expenseRepository).deleteSharesOfGroup(GROUP_ID);
        verify(expenseRepository).deleteByGroup(GROUP_ID);
        verify(settlementRepository).deleteByGroup(GROUP_ID);
        verify(groupRepository).delete(trip.group);
    }

    @Test
    void onlyTheOwnerCanDelete() {
        tripVisibleTo(KARIM);
        assertThrows(ForbiddenException.class, () -> service.delete(KARIM, GROUP_ID));
    }
}
