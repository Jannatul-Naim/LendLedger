package com.lendledger.event;

import com.lendledger.TestData;
import com.lendledger.TestData.Trip;
import com.lendledger.entity.GroupExpense;
import com.lendledger.entity.GroupSettlement;
import com.lendledger.enums.NotificationType;
import com.lendledger.enums.SplitType;
import com.lendledger.repository.ExpenseGroupRepository;
import com.lendledger.repository.GroupExpenseRepository;
import com.lendledger.repository.GroupSettlementRepository;
import com.lendledger.repository.UserRepository;
import com.lendledger.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.lendledger.TestData.DAY;
import static com.lendledger.TestData.share;
import static com.lendledger.TestData.taka;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Observer pattern for groups: who is told about what (never the person who did it).
 */
@ExtendWith(MockitoExtension.class)
class GroupNotificationListenerTest {

    @Mock private ExpenseGroupRepository groupRepository;
    @Mock private GroupExpenseRepository expenseRepository;
    @Mock private GroupSettlementRepository settlementRepository;
    @Mock private UserRepository userRepository;
    @Mock private NotificationService notificationService;
    @InjectMocks private GroupNotificationListener listener;

    private final Trip trip = new Trip();

    @Test
    void expenseIsAnnouncedToEveryoneWithAShareExceptTheCreator() {
        GroupExpense bus = trip.expenses.get(2);   // paid and added by Tanvir
        when(expenseRepository.findById(102L)).thenReturn(Optional.of(bus));

        listener.onExpenseAdded(new GroupExpenseAddedEvent(102L));

        verify(notificationService).notify(eq(trip.rahim), eq(NotificationType.GROUP_EXPENSE), anyString(),
                eq("Tanvir paid ৳ 3,000.00 for \"Bus\" in \"Cox's Bazar Trip\". Your share: ৳ 1,200.00."),
                eq("/groups/10"));
        verify(notificationService).notify(eq(trip.karim), any(), anyString(), anyString(), anyString());
        verify(notificationService, never()).notify(eq(trip.tanvir), any(), anyString(), anyString(), anyString());
    }

    @Test
    void aPayerWithoutAShareIsToldToo() {
        // Karim adds a gift that Rahim paid for Tanvir only
        GroupExpense gift = TestData.withId(new GroupExpense(trip.group, trip.rahim, trip.karim, "Gift",
                taka("500"), DAY, SplitType.EQUAL, null, List.of(share(trip.tanvir, "500"))), 103L);
        when(expenseRepository.findById(103L)).thenReturn(Optional.of(gift));

        listener.onExpenseAdded(new GroupExpenseAddedEvent(103L));

        verify(notificationService).notify(eq(trip.rahim), any(), anyString(),
                eq("Karim added \"Gift\" (৳ 500.00, paid by Rahim) in \"Cox's Bazar Trip\"."), anyString());
        verify(notificationService).notify(eq(trip.tanvir), any(), anyString(), anyString(), anyString());
        verify(notificationService, never()).notify(eq(trip.karim), any(), anyString(), anyString(), anyString());
    }

    @Test
    void settlementIsAnnouncedToTheOtherPerson() {
        GroupSettlement payment = trip.settlements.get(0);   // Tanvir recorded paying Rahim
        when(settlementRepository.findById(200L)).thenReturn(Optional.of(payment));

        listener.onSettlementAdded(new GroupSettlementAddedEvent(200L));

        verify(notificationService).notify(eq(trip.rahim), eq(NotificationType.GROUP_SETTLEMENT), anyString(),
                eq("Tanvir recorded that they paid you ৳ 1,000.00 in \"Cox's Bazar Trip\"."), eq("/groups/10"));
        verify(notificationService, never()).notify(eq(trip.tanvir), any(), anyString(), anyString(), anyString());
    }
}
