package com.lendledger.entity;

import com.lendledger.enums.SplitType;
import com.lendledger.exception.BusinessRuleException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One expense paid by a group member and divided between some members.
 * <p>
 * ENCAPSULATION: an expense is created in one go together with its shares, and the
 * constructor checks the most important rule: the shares add up EXACTLY to the amount.
 * There are no setters - to "edit" an expense, delete it and add it again.
 */
@Entity
@Table(name = "group_expenses")
public class GroupExpense extends BaseEntity {

    /** One person's share, before it becomes an {@link ExpenseShare} row. */
    public record ShareDraft(User user, BigDecimal amount, BigDecimal splitValue) {
    }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private ExpenseGroup group;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "paid_by_id", nullable = false)
    private User paidBy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_id", nullable = false)
    private User createdBy;

    @Column(nullable = false, length = 150)
    private String description;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "split_type", nullable = false, columnDefinition = "VARCHAR(20)")
    private SplitType splitType;

    @Column(length = 500)
    private String note;

    @OneToMany(mappedBy = "expense", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<ExpenseShare> shares = new ArrayList<>();

    protected GroupExpense() {
    }

    public GroupExpense(ExpenseGroup group, User paidBy, User createdBy, String description, BigDecimal amount,
                        LocalDate expenseDate, SplitType splitType, String note, List<ShareDraft> drafts) {
        if (description == null || description.isBlank()) {
            throw new BusinessRuleException("Description is required");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new BusinessRuleException("Amount must be greater than zero");
        }
        if (drafts == null || drafts.isEmpty()) {
            throw new BusinessRuleException("An expense needs at least one person to split with");
        }

        BigDecimal sum = BigDecimal.ZERO;
        Set<Long> users = new HashSet<>();
        for (ShareDraft draft : drafts) {
            if (!users.add(draft.user().getId())) {
                throw new BusinessRuleException("A person can have only one share per expense");
            }
            sum = sum.add(draft.amount());
        }
        if (sum.compareTo(amount) != 0) {
            throw new BusinessRuleException("The shares (" + sum + ") must add up to the amount (" + amount + ")");
        }

        this.group = group;
        this.paidBy = paidBy;
        this.createdBy = createdBy;
        this.description = description.trim();
        this.amount = amount;
        this.expenseDate = expenseDate;
        this.splitType = splitType;
        this.note = note;
        drafts.forEach(d -> shares.add(new ExpenseShare(this, d.user(), d.amount(), d.splitValue())));
    }

    /** May this user delete the expense? Its creator and the group owner may. */
    public boolean canBeDeletedBy(Long userId) {
        return createdBy.getId().equals(userId) || group.isOwnedBy(userId);
    }

    // ---------- getters ----------

    public ExpenseGroup getGroup() {
        return group;
    }

    public User getPaidBy() {
        return paidBy;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public SplitType getSplitType() {
        return splitType;
    }

    public String getNote() {
        return note;
    }

    public List<ExpenseShare> getShares() {
        return Collections.unmodifiableList(shares);
    }
}
