package com.lendledger.service;

import com.lendledger.dto.transaction.RepaymentRequest;
import com.lendledger.dto.transaction.ReturnItemRequest;
import com.lendledger.dto.transaction.TransactionResponse;
import com.lendledger.entity.Contact;
import com.lendledger.entity.MoneyTransaction;
import com.lendledger.entity.User;
import com.lendledger.enums.ItemCondition;
import com.lendledger.enums.Role;
import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.enums.ViewerRole;
import com.lendledger.event.DueReminderEvent;
import com.lendledger.event.RepaymentAddedEvent;
import com.lendledger.event.TransactionConfirmedEvent;
import com.lendledger.event.TransactionRejectedEvent;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.ForbiddenException;
import com.lendledger.mapper.TransactionMapper;
import com.lendledger.repository.RepaymentRepository;
import com.lendledger.repository.TransactionRepository;
import com.lendledger.service.impl.TransactionActionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Who may do what on a record, and that every action publishes its event (Observer).
 * Rahim (id 1) owns the record, Karim (id 2) is the linked counterparty.
 */
@ExtendWith(MockitoExtension.class)
class TransactionActionServiceImplTest {

    private static final Long RAHIM = 1L;
    private static final Long KARIM = 2L;
    private static final Long TX_ID = 5L;
    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    @Mock private TransactionRepository transactionRepository;
    @Mock private RepaymentRepository repaymentRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    private TransactionActionServiceImpl service;
    private User rahim;
    private Contact karimContact;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new TransactionActionServiceImpl(transactionRepository, repaymentRepository,
                new TransactionMapper(), eventPublisher, fixedClock);

        rahim = user("Rahim", RAHIM);
        karimContact = new Contact(rahim, "Karim", "01711111111", null, null);
        karimContact.linkTo(user("Karim", KARIM));
    }

    private static User user(String name, Long id) {
        User u = new User(name, name.toLowerCase() + "@test.com", null, "hash", Role.USER);
        ReflectionTestUtils.setField(u, "id", id);
        return u;
    }

    /** A money record visible to both Rahim and Karim. */
    private MoneyTransaction record(TransactionStatus status) {
        MoneyTransaction tx = new MoneyTransaction(rahim, karimContact, TransactionDirection.LEND,
                new BigDecimal("1000"), TODAY.minusDays(10), TODAY.plusDays(5), null, status);
        ReflectionTestUtils.setField(tx, "id", TX_ID);
        when(transactionRepository.findVisibleTo(any(), any())).thenReturn(Optional.of(tx));
        return tx;
    }

    // ---------- confirm / reject ----------

    @Test
    void counterpartyCanConfirmPendingRecord() {
        record(TransactionStatus.PENDING_CONFIRMATION);

        TransactionResponse response = service.confirm(KARIM, TX_ID);

        assertEquals(TransactionStatus.ACTIVE, response.status());
        assertEquals(ViewerRole.COUNTERPARTY, response.viewerRole());
        verify(eventPublisher).publishEvent(any(TransactionConfirmedEvent.class));
    }

    @Test
    void ownerCannotConfirmOwnRecord() {
        MoneyTransaction tx = record(TransactionStatus.PENDING_CONFIRMATION);

        assertThrows(ForbiddenException.class, () -> service.confirm(RAHIM, TX_ID));
        assertEquals(TransactionStatus.PENDING_CONFIRMATION, tx.getStatus());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void rejectCancelsTheRecord() {
        record(TransactionStatus.PENDING_CONFIRMATION);

        TransactionResponse response = service.reject(KARIM, TX_ID);

        assertEquals(TransactionStatus.CANCELLED, response.status());
        verify(eventPublisher).publishEvent(any(TransactionRejectedEvent.class));
    }

    @Test
    void confirmingAnActiveRecordIsRejected() {
        record(TransactionStatus.ACTIVE);
        assertThrows(BusinessRuleException.class, () -> service.confirm(KARIM, TX_ID));
    }

    // ---------- repayments / returns ----------

    @Test
    void ownerAddsRepayment() {
        record(TransactionStatus.ACTIVE);

        TransactionResponse response = service.addRepayment(RAHIM, TX_ID,
                new RepaymentRequest(new BigDecimal("400"), TODAY, "cash at office"));

        assertEquals(TransactionStatus.PARTIALLY_PAID, response.status());
        assertEquals(new BigDecimal("600"), response.money().remainingAmount());
        verify(eventPublisher).publishEvent(any(RepaymentAddedEvent.class));
    }

    @Test
    void counterpartyCannotAddRepayment() {
        record(TransactionStatus.ACTIVE);
        assertThrows(ForbiddenException.class, () -> service.addRepayment(KARIM, TX_ID,
                new RepaymentRequest(BigDecimal.TEN, TODAY, null)));
    }

    @Test
    void moneyRecordCannotBeMarkedReturned() {
        record(TransactionStatus.ACTIVE);
        assertThrows(BusinessRuleException.class, () -> service.markReturned(RAHIM, TX_ID,
                new ReturnItemRequest(ItemCondition.GOOD, TODAY)));
    }

    // ---------- reminders ----------

    @Test
    void reminderIsSentOncePerDay() {
        MoneyTransaction tx = record(TransactionStatus.ACTIVE);

        service.sendReminder(RAHIM, TX_ID);
        assertEquals(TODAY, tx.getLastReminderDate());
        verify(eventPublisher).publishEvent(any(DueReminderEvent.class));

        assertThrows(BusinessRuleException.class, () -> service.sendReminder(RAHIM, TX_ID));
    }

    @Test
    void reminderNeedsALinkedContact() {
        karimContact.unlink();
        record(TransactionStatus.ACTIVE);
        assertThrows(BusinessRuleException.class, () -> service.sendReminder(RAHIM, TX_ID));
    }
}
