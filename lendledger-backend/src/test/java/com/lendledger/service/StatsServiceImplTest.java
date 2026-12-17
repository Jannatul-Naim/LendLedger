package com.lendledger.service;

import com.lendledger.TestData;
import com.lendledger.dto.fastapi.DashboardRequest;
import com.lendledger.dto.fastapi.DashboardRequest.RecordRow;
import com.lendledger.entity.Contact;
import com.lendledger.entity.MoneyTransaction;
import com.lendledger.entity.Transaction;
import com.lendledger.entity.User;
import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.repository.TransactionRepository;
import com.lendledger.service.fastapi.FastApiClient;
import com.lendledger.service.impl.StatsServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static com.lendledger.TestData.DAY;
import static com.lendledger.TestData.KARIM;
import static com.lendledger.TestData.RAHIM;
import static com.lendledger.TestData.taka;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * The Java side of the dashboard: every record is sent to the Python service
 * from the VIEWER's side.
 */
@ExtendWith(MockitoExtension.class)
class StatsServiceImplTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 1);

    @Mock private TransactionRepository transactionRepository;
    @Mock private FastApiClient fastApiClient;

    private StatsServiceImpl service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new StatsServiceImpl(transactionRepository, fastApiClient, clock, 7);
    }

    @Test
    void sharedRecordsAreSentFromMySide() {
        User rahim = TestData.user("Rahim", RAHIM);
        User karim = TestData.user("Karim", KARIM);
        Contact meInKarimsBook = new Contact(karim, "Rahim", "01722222222", null, null);
        meInKarimsBook.linkTo(rahim);
        // Karim recorded "I LENT Rahim 500" ...
        MoneyTransaction shared = TestData.withId(new MoneyTransaction(karim, meInKarimsBook,
                TransactionDirection.LEND, taka("500"), DAY, DAY.plusDays(20), null, TransactionStatus.ACTIVE), 7L);
        when(transactionRepository.findAll(any(Specification.class), any(Sort.class)))
                .thenReturn(List.<Transaction>of(shared));

        service.dashboard(RAHIM, 6);

        ArgumentCaptor<DashboardRequest> sent = ArgumentCaptor.forClass(DashboardRequest.class);
        verify(fastApiClient).dashboard(sent.capture());
        DashboardRequest request = sent.getValue();
        assertEquals(TODAY, request.today());
        assertEquals(6, request.months());

        RecordRow row = request.records().get(0);
        assertEquals("BORROW", row.direction());   // ... so for Rahim it is "I BORROWED"
        assertEquals("Karim", row.personName());
        assertTrue(row.shared());
        assertEquals("MONEY", row.type());
        assertEquals(0, taka("500").compareTo(row.remainingAmount()));
    }

    @Test
    void myOwnRecordKeepsItsDirection() {
        User rahim = TestData.user("Rahim", RAHIM);
        Contact shuvo = new Contact(rahim, "Shuvo", "01733333333", null, null);
        MoneyTransaction mine = TestData.withId(new MoneyTransaction(rahim, shuvo, TransactionDirection.LEND,
                taka("200"), DAY, null, null, TransactionStatus.ACTIVE), 8L);

        RecordRow row = invokeToRow(mine, RAHIM);

        assertEquals("LEND", row.direction());
        assertEquals("Shuvo", row.personName());
        assertFalse(row.shared());
        assertNull(row.dueDate());
    }

    @Test
    void monthsMustBeBetween1And24() {
        assertThrows(BusinessRuleException.class, () -> service.dashboard(RAHIM, 0));
        assertThrows(BusinessRuleException.class, () -> service.dashboard(RAHIM, 25));
        verifyNoInteractions(fastApiClient);
    }

    /** {@code toRow} is package-private in another package, so we call it through the public flow. */
    private RecordRow invokeToRow(Transaction tx, Long viewerId) {
        when(transactionRepository.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of(tx));
        service.dashboard(viewerId, 1);
        ArgumentCaptor<DashboardRequest> sent = ArgumentCaptor.forClass(DashboardRequest.class);
        verify(fastApiClient).dashboard(sent.capture());
        return sent.getValue().records().get(0);
    }
}
