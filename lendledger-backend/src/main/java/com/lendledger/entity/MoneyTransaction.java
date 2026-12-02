package com.lendledger.entity;

import com.lendledger.enums.TransactionDirection;
import com.lendledger.enums.TransactionStatus;
import com.lendledger.enums.TransactionType;
import com.lendledger.exception.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Locale;

/**
 * A money lend/borrow record.
 * <p>
 * ENCAPSULATION: {@code paidAmount} has no setter. It only grows through
 * {@link #addRepayment(BigDecimal)}, which also moves the status
 * (ACTIVE -> PARTIALLY_PAID -> SETTLED) using the State pattern.
 * <p>
 * Note: repayment history and its REST endpoint come in Update 2. The rule itself
 * already lives here so it can be unit-tested now.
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
        return String.format(Locale.US, "৳ %,.2f", amount);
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

    /**
     * Record a (partial) repayment.
     * Rules: amount > 0, cannot pay more than what is left, record must be open
     * (ACTIVE, PARTIALLY_PAID or OVERDUE - the states that may reach SETTLED).
     */
    public void addRepayment(BigDecimal repayment) {
        requirePositive(repayment, "Repayment");
        if (!getStatus().canMoveTo(TransactionStatus.SETTLED)) {
            throw new BusinessRuleException("Repayments can only be added to an open record (status is "
                    + getStatus() + ")");
        }
        if (repayment.compareTo(getRemainingAmount()) > 0) {
            throw new BusinessRuleException("Repayment " + repayment + " is more than the remaining amount "
                    + getRemainingAmount());
        }

        this.paidAmount = paidAmount.add(repayment);

        if (isSettled()) {
            changeStatus(TransactionStatus.SETTLED);
        } else if (getStatus() != TransactionStatus.PARTIALLY_PAID) {
            changeStatus(TransactionStatus.PARTIALLY_PAID);
        }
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
}
