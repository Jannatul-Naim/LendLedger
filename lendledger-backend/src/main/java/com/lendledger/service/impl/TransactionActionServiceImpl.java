package com.lendledger.service.impl;

import com.lendledger.dto.transaction.RepaymentRequest;
import com.lendledger.dto.transaction.RepaymentResponse;
import com.lendledger.dto.transaction.ReturnItemRequest;
import com.lendledger.dto.transaction.TransactionResponse;
import com.lendledger.entity.ItemTransaction;
import com.lendledger.entity.MoneyTransaction;
import com.lendledger.entity.Transaction;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.event.DueReminderEvent;
import com.lendledger.event.ItemReturnedEvent;
import com.lendledger.event.RepaymentAddedEvent;
import com.lendledger.event.TransactionCancelledEvent;
import com.lendledger.event.TransactionConfirmedEvent;
import com.lendledger.event.TransactionRejectedEvent;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.exception.ForbiddenException;
import com.lendledger.exception.ResourceNotFoundException;
import com.lendledger.mapper.TransactionMapper;
import com.lendledger.repository.RepaymentRepository;
import com.lendledger.repository.TransactionRepository;
import com.lendledger.service.TransactionActionService;
import com.lendledger.util.TextUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

/**
 * Each method follows the same 4 steps:
 * <ol>
 *   <li>load the record and check WHO is asking (owner or counterparty),</li>
 *   <li>call a method on the entity - the entity enforces the rules (Encapsulation + State),</li>
 *   <li>publish an event (Observer) - the listener sends the notifications,</li>
 *   <li>return the updated record as a DTO.</li>
 * </ol>
 * Records the user cannot see answer with 404 (like in Update 1). A record the user CAN see
 * but whose action belongs to the other side answers with 403.
 */
@Service
public class TransactionActionServiceImpl implements TransactionActionService {

    private final TransactionRepository transactionRepository;
    private final RepaymentRepository repaymentRepository;
    private final TransactionMapper transactionMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public TransactionActionServiceImpl(TransactionRepository transactionRepository,
                                        RepaymentRepository repaymentRepository,
                                        TransactionMapper transactionMapper,
                                        ApplicationEventPublisher eventPublisher,
                                        Clock clock) {
        this.transactionRepository = transactionRepository;
        this.repaymentRepository = repaymentRepository;
        this.transactionMapper = transactionMapper;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    // ===================== owner actions =====================

    @Override
    @Transactional
    public TransactionResponse addRepayment(Long userId, Long transactionId, RepaymentRequest request) {
        Transaction transaction = findAsOwner(userId, transactionId);
        if (!(transaction instanceof MoneyTransaction money)) {
            throw new BusinessRuleException("Repayments are only for money records. Use 'mark returned' for items.");
        }

        money.addRepayment(request.amount(), request.paidDate(), TextUtils.trimToNull(request.note()));
        transactionRepository.flush();   // so the new repayment gets its id now

        eventPublisher.publishEvent(new RepaymentAddedEvent(money.getId(), request.amount()));
        return transactionMapper.toResponse(money, userId);
    }

    @Override
    @Transactional
    public TransactionResponse markReturned(Long userId, Long transactionId, ReturnItemRequest request) {
        Transaction transaction = findAsOwner(userId, transactionId);
        if (!(transaction instanceof ItemTransaction item)) {
            throw new BusinessRuleException("Only item records can be marked as returned. Add a repayment instead.");
        }
        if (!item.isOpen()) {
            throw new BusinessRuleException("Only an open record can be marked as returned (status is "
                    + item.getStatus() + ")");
        }

        item.markReturned(request.conditionReturned(), request.returnedDate());
        eventPublisher.publishEvent(new ItemReturnedEvent(item.getId()));
        return transactionMapper.toResponse(item, userId);
    }

    @Override
    @Transactional
    public TransactionResponse cancel(Long userId, Long transactionId) {
        Transaction transaction = findAsOwner(userId, transactionId);
        transaction.cancel();   // the State pattern only allows this from PENDING_CONFIRMATION or ACTIVE
        eventPublisher.publishEvent(new TransactionCancelledEvent(transaction.getId()));
        return transactionMapper.toResponse(transaction, userId);
    }

    @Override
    @Transactional
    public TransactionResponse sendReminder(Long userId, Long transactionId) {
        Transaction transaction = findAsOwner(userId, transactionId);
        LocalDate today = LocalDate.now(clock);

        if (!transaction.hasCounterparty()) {
            throw new BusinessRuleException("Reminders can only be sent to contacts who are registered "
                    + "LendLedger users (link the contact by phone or email)");
        }
        if (!transaction.isOpen()) {
            throw new BusinessRuleException("Reminders can only be sent for open records (status is "
                    + transaction.getStatus() + ")");
        }
        if (transaction.wasRemindedOn(today)) {
            throw new BusinessRuleException("A reminder for this record was already sent today");
        }

        transaction.recordReminderSent(today);
        eventPublisher.publishEvent(new DueReminderEvent(transaction.getId(), true));
        return transactionMapper.toResponse(transaction, userId);
    }

    // ===================== counterparty actions =====================

    @Override
    @Transactional
    public TransactionResponse confirm(Long userId, Long transactionId) {
        Transaction transaction = findAsCounterparty(userId, transactionId);
        requirePending(transaction);
        transaction.confirm();
        eventPublisher.publishEvent(new TransactionConfirmedEvent(transaction.getId()));
        return transactionMapper.toResponse(transaction, userId);
    }

    @Override
    @Transactional
    public TransactionResponse reject(Long userId, Long transactionId) {
        Transaction transaction = findAsCounterparty(userId, transactionId);
        requirePending(transaction);
        transaction.cancel();
        eventPublisher.publishEvent(new TransactionRejectedEvent(transaction.getId()));
        return transactionMapper.toResponse(transaction, userId);
    }

    // ===================== both =====================

    @Override
    @Transactional(readOnly = true)
    public List<RepaymentResponse> listRepayments(Long userId, Long transactionId) {
        findVisible(userId, transactionId);   // 404 if the user may not see this record
        return repaymentRepository.findByTransactionIdOrderByPaidDateAscIdAsc(transactionId).stream()
                .map(transactionMapper::toRepaymentResponse)
                .toList();
    }

    // ===================== helpers =====================

    private Transaction findVisible(Long userId, Long transactionId) {
        return transactionRepository.findVisibleTo(transactionId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction", transactionId));
    }

    private Transaction findAsOwner(Long userId, Long transactionId) {
        Transaction transaction = findVisible(userId, transactionId);
        if (!transaction.isOwnedBy(userId)) {
            // the counterparty can see the record but may not change it
            throw new ForbiddenException("Only " + transaction.getOwner().getFullName()
                    + ", who created this record, can do this");
        }
        return transaction;
    }

    private Transaction findAsCounterparty(Long userId, Long transactionId) {
        Transaction transaction = findVisible(userId, transactionId);
        if (!transaction.isCounterparty(userId)) {
            throw new ForbiddenException("Only the other person can confirm or reject a record");
        }
        return transaction;
    }

    private static void requirePending(Transaction transaction) {
        if (transaction.getStatus() != TransactionStatus.PENDING_CONFIRMATION) {
            throw new BusinessRuleException("This record is not waiting for confirmation (status is "
                    + transaction.getStatus() + ")");
        }
    }
}
