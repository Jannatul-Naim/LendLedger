package com.lendledger.service.impl;

import com.lendledger.entity.Transaction;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.event.DueReminderEvent;
import com.lendledger.event.TransactionOverdueEvent;
import com.lendledger.repository.TransactionRepository;
import com.lendledger.service.DueDateService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Overdue detection and "due soon" reminders.
 * The entities still decide whether a move is allowed (State pattern); this class
 * only finds the records and publishes events (Observer) for the notifications.
 */
@Service
public class DueDateServiceImpl implements DueDateService {

    /** Records that can still become overdue (OVERDUE itself is already there). */
    private static final Set<TransactionStatus> NOT_YET_OVERDUE =
            EnumSet.of(TransactionStatus.ACTIVE, TransactionStatus.PARTIALLY_PAID);

    private final TransactionRepository transactionRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final int daysBefore;

    public DueDateServiceImpl(TransactionRepository transactionRepository,
                              ApplicationEventPublisher eventPublisher,
                              @Value("${app.reminders.days-before:1}") int daysBefore) {
        this.transactionRepository = transactionRepository;
        this.eventPublisher = eventPublisher;
        this.daysBefore = daysBefore;
    }

    @Override
    @Transactional
    public int markOverdueRecords(LocalDate today) {
        List<Transaction> pastDue = transactionRepository.findPastDue(NOT_YET_OVERDUE, today);
        for (Transaction transaction : pastDue) {
            transaction.markOverdue();
            eventPublisher.publishEvent(new TransactionOverdueEvent(transaction.getId()));
        }
        return pastDue.size();
    }

    @Override
    @Transactional
    public int sendDueSoonReminders(LocalDate today) {
        LocalDate dueDate = today.plusDays(daysBefore);
        List<Transaction> dueSoon = transactionRepository.findDueOnWithoutReminder(NOT_YET_OVERDUE, dueDate, today);
        for (Transaction transaction : dueSoon) {
            transaction.recordReminderSent(today);   // never twice on the same day
            eventPublisher.publishEvent(new DueReminderEvent(transaction.getId(), false));
        }
        return dueSoon.size();
    }
}
