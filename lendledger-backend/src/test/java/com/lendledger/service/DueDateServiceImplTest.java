package com.lendledger.service;

import com.lendledger.entity.Contact;
import com.lendledger.entity.MoneyTransaction;
import com.lendledger.entity.Transaction;
import com.lendledger.entity.User;
import com.lendledger.enums.Role;
import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.event.DueReminderEvent;
import com.lendledger.event.TransactionOverdueEvent;
import com.lendledger.repository.TransactionRepository;
import com.lendledger.service.impl.DueDateServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The scheduler's daily work, tested with a fixed "today".
 */
@ExtendWith(MockitoExtension.class)
class DueDateServiceImplTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    @Mock private TransactionRepository transactionRepository;
    @Mock private ApplicationEventPublisher eventPublisher;

    private DueDateServiceImpl service;
    private User owner;
    private Contact contact;

    @BeforeEach
    void setUp() {
        service = new DueDateServiceImpl(transactionRepository, eventPublisher, 1);
        owner = new User("Rahim", "rahim@test.com", null, "hash", Role.USER);
        contact = new Contact(owner, "Karim", "01711111111", null, null);
    }

    private MoneyTransaction record(LocalDate dueDate) {
        return new MoneyTransaction(owner, contact, TransactionDirection.LEND, new BigDecimal("500"),
                TODAY.minusDays(30), dueDate, null, TransactionStatus.ACTIVE);
    }

    @Test
    void pastDueRecordsBecomeOverdue() {
        MoneyTransaction a = record(TODAY.minusDays(1));
        MoneyTransaction b = record(TODAY.minusDays(9));
        b.addRepayment(new BigDecimal("100"), TODAY.minusDays(20), null);   // PARTIALLY_PAID
        when(transactionRepository.findPastDue(anyCollection(), eq(TODAY))).thenReturn(List.<Transaction>of(a, b));

        int count = service.markOverdueRecords(TODAY);

        assertEquals(2, count);
        assertEquals(TransactionStatus.OVERDUE, a.getStatus());
        assertEquals(TransactionStatus.OVERDUE, b.getStatus());
        verify(eventPublisher, times(2)).publishEvent(any(TransactionOverdueEvent.class));
    }

    @Test
    void dueTomorrowGetsOneReminder() {
        MoneyTransaction tx = record(TODAY.plusDays(1));
        when(transactionRepository.findDueOnWithoutReminder(anyCollection(), eq(TODAY.plusDays(1)), eq(TODAY)))
                .thenReturn(List.<Transaction>of(tx));

        int count = service.sendDueSoonReminders(TODAY);

        assertEquals(1, count);
        assertEquals(TODAY, tx.getLastReminderDate());   // so tomorrow's query skips it today
        verify(eventPublisher).publishEvent(any(DueReminderEvent.class));
    }
}
