package com.lendledger.event;

import com.lendledger.entity.ItemTransaction;
import com.lendledger.entity.MoneyTransaction;
import com.lendledger.entity.Transaction;
import com.lendledger.entity.User;
import com.lendledger.enums.NotificationType;
import com.lendledger.enums.TransactionDirection;
import com.lendledger.repository.TransactionRepository;
import com.lendledger.service.NotificationService;
import com.lendledger.util.DisplayFormat;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

import java.util.function.Consumer;

/**
 * OBSERVER PATTERN - the observer.
 * <p>
 * Each method "listens" for one event type and decides WHO gets notified and WHAT the
 * text says. The services that publish the events know nothing about notifications.
 * <p>
 * {@code @TransactionalEventListener} runs AFTER the service's database transaction
 * has committed - so we never notify about a change that was rolled back.
 * Because that transaction is already finished, each method opens a new one
 * ({@code REQUIRES_NEW}) to load data and save the notifications.
 * <p>
 * Wording rule: the record's direction is stored from the OWNER's side. For the
 * counterparty we flip it ("Rahim lent" becomes "you borrowed from Rahim").
 */
@Component
public class TransactionNotificationListener {

    private final TransactionRepository transactionRepository;
    private final NotificationService notificationService;

    public TransactionNotificationListener(TransactionRepository transactionRepository,
                                           NotificationService notificationService) {
        this.transactionRepository = transactionRepository;
        this.notificationService = notificationService;
    }

    // ===================== record lifecycle =====================

    @TransactionalEventListener(fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onCreated(TransactionCreatedEvent event) {
        withRecord(event, tx -> {
            if (!tx.hasCounterparty()) return;   // nobody to ask
            String what = tx.getDirection() == TransactionDirection.LEND
                    ? "you borrowed " + tx.getDisplayValue() + " from them"
                    : "you lent " + tx.getDisplayValue() + " to them";
            notifyCounterparty(tx, NotificationType.CONFIRMATION_REQUEST, "Please confirm a record",
                    ownerName(tx) + " recorded that " + what + " on " + DisplayFormat.date(tx.getTransactionDate())
                            + ". Please confirm or reject it.");
        });
    }

    @TransactionalEventListener(fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onConfirmed(TransactionConfirmedEvent event) {
        withRecord(event, tx -> notifyOwner(tx, NotificationType.CONFIRMED, "Record confirmed",
                counterpartyName(tx) + " confirmed your record: " + tx.getDisplayValue() + "."));
    }

    @TransactionalEventListener(fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onRejected(TransactionRejectedEvent event) {
        withRecord(event, tx -> notifyOwner(tx, NotificationType.REJECTED, "Record rejected",
                counterpartyName(tx) + " rejected your record: " + tx.getDisplayValue() + ". It is now cancelled."));
    }

    @TransactionalEventListener(fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onCancelled(TransactionCancelledEvent event) {
        withRecord(event, tx -> notifyCounterparty(tx, NotificationType.CANCELLED, "Record cancelled",
                ownerName(tx) + " cancelled the record: " + tx.getDisplayValue() + "."));
    }

    // ===================== repayments / returns =====================

    @TransactionalEventListener(fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onRepayment(RepaymentAddedEvent event) {
        withRecord(event, tx -> {
            String remaining = (tx instanceof MoneyTransaction money)
                    ? " Remaining: " + DisplayFormat.taka(money.getRemainingAmount()) + "."
                    : "";
            notifyCounterparty(tx, NotificationType.REPAYMENT, "Repayment recorded",
                    ownerName(tx) + " recorded a repayment of " + DisplayFormat.taka(event.getAmount())
                            + " for " + tx.getDisplayValue() + "." + remaining);
        });
    }

    @TransactionalEventListener(fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onItemReturned(ItemReturnedEvent event) {
        withRecord(event, tx -> {
            String item = (tx instanceof ItemTransaction it) ? it.getItemName() : tx.getDisplayValue();
            notifyCounterparty(tx, NotificationType.ITEM_RETURNED, "Item returned",
                    ownerName(tx) + " marked \"" + item + "\" as returned.");
        });
    }

    // ===================== due dates =====================

    @TransactionalEventListener(fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onOverdue(TransactionOverdueEvent event) {
        withRecord(event, tx -> {
            String due = DisplayFormat.date(tx.getDueDate());
            notifyOwner(tx, NotificationType.OVERDUE, "Record overdue",
                    tx.getDisplayValue() + " with " + tx.getContact().getName() + " was due on " + due + ".");
            notifyCounterparty(tx, NotificationType.OVERDUE, "Record overdue",
                    tx.getDisplayValue() + " with " + ownerName(tx) + " was due on " + due + ".");
        });
    }

    @TransactionalEventListener(fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onReminder(DueReminderEvent event) {
        withRecord(event, tx -> {
            String due = DisplayFormat.date(tx.getDueDate());
            if (event.isManual()) {
                String when = tx.getDueDate() == null ? "" : " (due " + due + ")";
                notifyCounterparty(tx, NotificationType.REMINDER, "Reminder from " + ownerName(tx),
                        ownerName(tx) + " reminds you about " + tx.getDisplayValue() + when + ".");
            } else {
                notifyOwner(tx, NotificationType.DUE_SOON, "Due soon",
                        tx.getDisplayValue() + " with " + tx.getContact().getName() + " is due on " + due + ".");
                notifyCounterparty(tx, NotificationType.DUE_SOON, "Due soon",
                        tx.getDisplayValue() + " with " + ownerName(tx) + " is due on " + due + ".");
            }
        });
    }

    // ===================== helpers =====================

    private void withRecord(TransactionEvent event, Consumer<Transaction> action) {
        transactionRepository.findWithParties(event.getTransactionId()).ifPresent(action);
    }

    private void notifyOwner(Transaction tx, NotificationType type, String title, String message) {
        notificationService.notify(tx.getOwner(), type, title, message, link(tx));
    }

    private void notifyCounterparty(Transaction tx, NotificationType type, String title, String message) {
        User counterparty = tx.getCounterparty();
        if (counterparty != null) {
            notificationService.notify(counterparty, type, title, message, link(tx));
        }
    }

    private static String link(Transaction tx) {
        return "/transactions/" + tx.getId();
    }

    private static String ownerName(Transaction tx) {
        return tx.getOwner().getFullName();
    }

    private static String counterpartyName(Transaction tx) {
        return tx.hasCounterparty() ? tx.getCounterparty().getFullName() : tx.getContact().getName();
    }
}
