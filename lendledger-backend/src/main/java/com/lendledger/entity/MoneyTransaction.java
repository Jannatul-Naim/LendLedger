package com.lendledger.entity;

import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.enums.TransactionType;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.util.DisplayFormat;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A money lend/borrow record.
 * <p>
 * ENCAPSULATION: {@code paidAmount} has no setter. It only grows through
 * {@link #addRepayment(BigDecimal, LocalDate, String)}, which in ONE step
 * <ol>
 *   <li>adds a {@link Repayment} row to the history,</li>
 *   <li>increases paidAmount,</li>
 *   <li>moves the status (ACTIVE -> PARTIALLY_PAID -> SETTLED) using the State pattern.</li>
 * </ol>
 * The history list is only exposed read-only, so nobody can add a Repayment without
 * updating the amount and status too.
 */
@Entity
@Table(name = "money_transactions")
@PrimaryKeyJoinColumn(name = "id")
@DiscriminatorValue("MONEY")
public class MoneyTransaction extends Transaction {

    /** Money is ALWAYS BigDecimal - never double (double has rounding errors). */
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "paid_amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    /** Repayment history. cascade = saving the record also saves new repayments. */
    @OneToMany(mappedBy = "transaction", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("paidDate ASC, id ASC")
    private List<Repayment> repayments = new ArrayList<>();

    protected MoneyTransaction() {
    }

    public MoneyTransaction(User owner, Contact contact, TransactionDirection direction,
                            BigDecimal amount, LocalDate transactionDate, LocalDate dueDate,
                            String note, TransactionStatus initialStatus) {
        super(owner, contact, direction, transactionDate, dueDate, note, initialStatus);
        this.amount = requirePositive(amount, "Amount");
        this.paidAmount = BigDecimal.ZERO;
    }

    // ---------- polymorphic methods ----------

    @Override
    public String getDisplayValue() {
        return DisplayFormat.taka(amount);
    }

    @Override
    public boolean isSettled() {
        return getRemainingAmount().signum() == 0;
    }

    @Override
    public TransactionType getType() {
        return TransactionType.MONEY;
    }

    // ---------- behaviour ----------

    /** How much is still owed. */
    public BigDecimal getRemainingAmount() {
        return amount.subtract(paidAmount);
    }

    /** Shortcut: a repayment paid today, without a note. */
    public Repayment addRepayment(BigDecimal repayment) {
        return addRepayment(repayment, LocalDate.now(), null);
    }

    /**
     * Record a (partial) repayment and return the new history entry.
     * Rules: amount > 0, cannot pay more than what is left, the paid date cannot be
     * before the transaction date, and the record must be open
     * (ACTIVE, PARTIALLY_PAID or OVERDUE - the states that may reach SETTLED).
     */
    public Repayment addRepayment(BigDecimal repayment, LocalDate paidDate, String note) {
        requirePositive(repayment, "Repayment");
        if (paidDate == null || paidDate.isBefore(getTransactionDate())) {
            throw new BusinessRuleException("Repayment date cannot be before the transaction date");
        }
        if (!getStatus().canMoveTo(TransactionStatus.SETTLED)) {
            throw new BusinessRuleException("Repayments can only be added to an open record (status is "
                    + getStatus() + ")");
        }
        if (repayment.compareTo(getRemainingAmount()) > 0) {
            throw new BusinessRuleException("Repayment " + repayment + " is more than the remaining amount "
                    + getRemainingAmount());
        }

        Repayment entry = new Repayment(this, repayment, paidDate, note);
        repayments.add(entry);
        this.paidAmount = paidAmount.add(repayment);

        if (isSettled()) {
            changeStatus(TransactionStatus.SETTLED);
        } else if (getStatus() != TransactionStatus.PARTIALLY_PAID) {
            changeStatus(TransactionStatus.PARTIALLY_PAID);
        }
        return entry;
    }

    /** Change the amount. Only possible while editable (before any repayment). */
    public void changeAmount(BigDecimal newAmount) {
        ensureEditable();
        BigDecimal checked = requirePositive(newAmount, "Amount");
        if (checked.compareTo(paidAmount) < 0) {
            throw new BusinessRuleException("Amount cannot be less than what is already paid");
        }
        this.amount = checked;
    }

    private static BigDecimal requirePositive(BigDecimal value, String label) {
        if (value == null || value.signum() <= 0) {
            throw new BusinessRuleException(label + " must be greater than zero");
        }
        return value;
    }

    // ---------- getters ----------

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getPaidAmount() {
        return paidAmount;
    }

    /** Read-only view of the history - use addRepayment() to add to it. */
    public List<Repayment> getRepayments() {
        return Collections.unmodifiableList(repayments);
    }
}
