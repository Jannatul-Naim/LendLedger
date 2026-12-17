package com.lendledger.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One (partial) repayment of a money record - the repayment HISTORY.
 * <p>
 * ENCAPSULATION: the constructor is package-private, so only
 * {@link MoneyTransaction#addRepayment} can create a Repayment. That guarantees
 * paidAmount and the status are always updated together with the history.
 */
@Entity
@Table(name = "repayments")
public class Repayment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transaction_id", nullable = false)
    private MoneyTransaction transaction;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "paid_date", nullable = false)
    private LocalDate paidDate;

    @Column(length = 500)
    private String note;

    protected Repayment() {
    }

    Repayment(MoneyTransaction transaction, BigDecimal amount, LocalDate paidDate, String note) {
        this.transaction = transaction;
        this.amount = amount;
        this.paidDate = paidDate;
        this.note = note;
    }

    public MoneyTransaction getTransaction() {
        return transaction;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getPaidDate() {
        return paidDate;
    }

    public String getNote() {
        return note;
    }
}
