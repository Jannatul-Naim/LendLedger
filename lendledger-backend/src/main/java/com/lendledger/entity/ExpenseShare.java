package com.lendledger.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * How much one person owes for one group expense.
 * Created only by {@link GroupExpense} (package-private constructor).
 */
@Entity
@Table(name = "expense_shares")
public class ExpenseShare extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "expense_id", nullable = false)
    private GroupExpense expense;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    /** What the user typed: percent, weight or exact amount (null for an equal split). */
    @Column(name = "split_value", precision = 15, scale = 4)
    private BigDecimal splitValue;

    protected ExpenseShare() {
    }

    ExpenseShare(GroupExpense expense, User user, BigDecimal amount, BigDecimal splitValue) {
        this.expense = expense;
        this.user = user;
        this.amount = amount;
        this.splitValue = splitValue;
    }

    public GroupExpense getExpense() {
        return expense;
    }

    public User getUser() {
        return user;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getSplitValue() {
        return splitValue;
    }
}
