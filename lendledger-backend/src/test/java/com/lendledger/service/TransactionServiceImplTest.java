package com.lendledger.service;

import com.lendledger.dto.transaction.CreateMoneyTransactionRequest;
import com.lendledger.dto.transaction.TransactionResponse;
import com.lendledger.entity.Contact;
import com.lendledger.entity.MoneyTransaction;
import com.lendledger.entity.Transaction;
import com.lendledger.entity.User;
import com.lendledger.enums.Role;
import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.enums.ViewerRole;
import com.lendledger.event.TransactionCreatedEvent;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.ResourceNotFoundException;
import com.lendledger.factory.TransactionFactory;
import com.lendledger.mapper.TransactionMapper;
import com.lendledger.repository.ContactRepository;
import com.lendledger.repository.TransactionRepository;
import com.lendledger.repository.UserRepository;
import com.lendledger.service.impl.TransactionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit test of TransactionServiceImpl with MOCKED repositories (Mockito).
 * No database and no Spring context are started - so the test runs in milliseconds.
 * The real TransactionFactory and TransactionMapper are used because they have no dependencies.
 */
@ExtendWith(MockitoExtension.class)
class TransactionServiceImplTest {

    private static final Long OWNER_ID = 1L;
    private static final Long OTHER_USER_ID = 2L;

    @Mock private TransactionRepository transactionRepository;
    @Mock private ContactRepository contactRepository;
    @Mock private UserRepository userRepository;
    @Mock private FileStorageService fileStorageService;
    @Mock private ApplicationEventPublisher eventPublisher;

    private TransactionServiceImpl service;
    private User owner;
    private Contact contact;

    @BeforeEach
    void setUp() {
        service = new TransactionServiceImpl(transactionRepository, contactRepository, userRepository,
                new TransactionFactory(), new TransactionMapper(), fileStorageService, eventPublisher);

        owner = new User("Rahim", "rahim@test.com", null, "hash", Role.USER);
        ReflectionTestUtils.setField(owner, "id", OWNER_ID);   // ids normally come from the DB
        contact = new Contact(owner, "Karim", "01711111111", null, null);
        ReflectionTestUtils.setField(contact, "id", 10L);
    }

    private CreateMoneyTransactionRequest moneyRequest() {
        return new CreateMoneyTransactionRequest(10L, TransactionDirection.LEND, new BigDecimal("2500"),
                LocalDate.now(), LocalDate.now().plusDays(10), "for books");
    }

    @Test
    void createMoney_withUnlinkedContact_savesActiveRecord() {
        when(contactRepository.findByIdAndOwnerId(10L, OWNER_ID)).thenReturn(Optional.of(contact));
        when(userRepository.getReferenceById(OWNER_ID)).thenReturn(owner);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse response = service.createMoney(OWNER_ID, moneyRequest());

        ArgumentCaptor<Transaction> saved = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(saved.capture());

        // the factory built the right subclass with the right starting status
        assertEquals(MoneyTransaction.class, saved.getValue().getClass());
        assertEquals(TransactionStatus.ACTIVE, response.status());
        assertEquals(new BigDecimal("2500"), response.money().amount());
        assertEquals("Karim", response.contactName());
        assertEquals("৳ 2,500.00", response.displayValue());
    }

    @Test
    void createMoney_withLinkedContact_startsPendingConfirmation() {
        User registeredFriend = new User("Karim", "karim@test.com", "01711111111", "hash", Role.USER);
        ReflectionTestUtils.setField(registeredFriend, "id", OTHER_USER_ID);
        contact.linkTo(registeredFriend);

        when(contactRepository.findByIdAndOwnerId(10L, OWNER_ID)).thenReturn(Optional.of(contact));
        when(userRepository.getReferenceById(OWNER_ID)).thenReturn(owner);
        when(transactionRepository.save(any(Transaction.class))).thenAnswer(inv -> inv.getArgument(0));

        TransactionResponse response = service.createMoney(OWNER_ID, moneyRequest());

        assertEquals(TransactionStatus.PENDING_CONFIRMATION, response.status());
        assertTrue(response.contactLinked());
        // Observer: the service only publishes an event; the listener notifies Karim
        verify(eventPublisher).publishEvent(any(TransactionCreatedEvent.class));
    }

    @Test
    void createMoney_withSomeoneElsesContact_throwsNotFound() {
        // the repository finds nothing because the contact does not belong to OTHER_USER_ID
        when(contactRepository.findByIdAndOwnerId(10L, OTHER_USER_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.createMoney(OTHER_USER_ID, moneyRequest()));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void get_recordOfAnotherUser_throwsNotFound() {
        when(transactionRepository.findVisibleTo(99L, OTHER_USER_ID)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.get(OTHER_USER_ID, 99L));
    }

    @Test
    void get_byCounterparty_returnsCounterpartyView() {
        User karim = new User("Karim", "karim@test.com", "01711111111", "hash", Role.USER);
        ReflectionTestUtils.setField(karim, "id", OTHER_USER_ID);
        contact.linkTo(karim);
        MoneyTransaction tx = new MoneyTransaction(owner, contact, TransactionDirection.LEND, BigDecimal.TEN,
                LocalDate.now(), null, null, TransactionStatus.PENDING_CONFIRMATION);
        when(transactionRepository.findVisibleTo(5L, OTHER_USER_ID)).thenReturn(Optional.of(tx));

        TransactionResponse response = service.get(OTHER_USER_ID, 5L);

        assertEquals(ViewerRole.COUNTERPARTY, response.viewerRole());
        assertEquals("Rahim", response.ownerName());
    }

    @Test
    void delete_activeRecord_isAllowed() {
        MoneyTransaction tx = new MoneyTransaction(owner, contact, TransactionDirection.LEND, BigDecimal.TEN,
                LocalDate.now(), null, null, TransactionStatus.ACTIVE);
        when(transactionRepository.findByIdAndOwnerId(5L, OWNER_ID)).thenReturn(Optional.of(tx));

        service.delete(OWNER_ID, 5L);

        verify(transactionRepository).delete(tx);
    }

    @Test
    void delete_partiallyPaidRecord_isRejected() {
        MoneyTransaction tx = new MoneyTransaction(owner, contact, TransactionDirection.LEND, BigDecimal.TEN,
                LocalDate.now(), null, null, TransactionStatus.ACTIVE);
        tx.addRepayment(BigDecimal.ONE);   // now PARTIALLY_PAID
        when(transactionRepository.findByIdAndOwnerId(5L, OWNER_ID)).thenReturn(Optional.of(tx));

        assertThrows(BusinessRuleException.class, () -> service.delete(OWNER_ID, 5L));
        verify(transactionRepository, never()).delete(any(Transaction.class));
    }
}
