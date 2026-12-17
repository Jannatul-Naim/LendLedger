package com.lendledger.entity;

import com.lendledger.exception.BusinessRuleException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * "fromUser paid toUser X Taka" inside a group - this is how group debts are paid back.
 * Only amounts are stored (no payment method).
 */
@Entity
@Table(name = "group_settlements")
public class GroupSettlement extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private ExpenseGroup group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "from_user_id", nullable = false)
    private User fromUser;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "to_user_id", nullable = false)
    private User toUser;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "settled_date", nullable = false)
    private LocalDate settledDate;

    @Column(length = 500)
    private String note;

    protected GroupSettlement() {
    }

    public GroupSettlement(ExpenseGroup group, User fromUser, User toUser, User createdBy, BigDecimal amount,
                           LocalDate settledDate, String note) {
        if (fromUser.getId().equals(toUser.getId())) {
            throw new BusinessRuleException("A person cannot pay himself");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new BusinessRuleException("Amount must be greater than zero");
        }
        this.group = group;
        this.fromUser = fromUser;
        this.toUser = toUser;
        this.createdBy = createdBy;
        this.amount = amount;
        this.settledDate = settledDate;
        this.note = note;
    }

    public boolean involves(Long userId) {
        return fromUser.getId().equals(userId) || toUser.getId().equals(userId);
    }

    /** Its creator and the group owner may delete a payment. */
    public boolean canBeDeletedBy(Long userId) {
        return createdBy.getId().equals(userId) || group.isOwnedBy(userId);
    }

    public ExpenseGroup getGroup() {
        return group;
    }

    public User getFromUser() {
        return fromUser;
    }

    public User getToUser() {
        return toUser;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getSettledDate() {
        return settledDate;
    }

    public String getNote() {
        return note;
    }
}
