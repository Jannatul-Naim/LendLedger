package com.lendledger.enums;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/**
 * STATE PATTERN.
 * <p>
 * Every status knows which statuses it may move to next. Each constant overrides
 * {@link #allowedNext()}, so the transition rules live in ONE place and the
 * Transaction entity simply asks {@code status.canMoveTo(next)}.
 *
 * <pre>
 * PENDING_CONFIRMATION -> ACTIVE, CANCELLED
 * ACTIVE               -> PARTIALLY_PAID, OVERDUE, SETTLED, CANCELLED
 * PARTIALLY_PAID       -> OVERDUE, SETTLED
 * OVERDUE              -> PARTIALLY_PAID, SETTLED
 * SETTLED, CANCELLED   -> (final, nothing)
 * </pre>
 */
public enum TransactionStatus {

    PENDING_CONFIRMATION {
        @Override
        public Set<TransactionStatus> allowedNext() {
            return EnumSet.of(ACTIVE, CANCELLED);
        }
    },
    ACTIVE {
        @Override
        public Set<TransactionStatus> allowedNext() {
            return EnumSet.of(PARTIALLY_PAID, OVERDUE, SETTLED, CANCELLED);
        }
    },
    PARTIALLY_PAID {
        @Override
        public Set<TransactionStatus> allowedNext() {
            return EnumSet.of(OVERDUE, SETTLED);
        }
    },
    OVERDUE {
        @Override
        public Set<TransactionStatus> allowedNext() {
            return EnumSet.of(PARTIALLY_PAID, SETTLED);
        }
    },
    SETTLED {
        @Override
        public Set<TransactionStatus> allowedNext() {
            return Collections.emptySet();
        }
    },
    CANCELLED {
        @Override
        public Set<TransactionStatus> allowedNext() {
            return Collections.emptySet();
        }
    };

    /** The statuses this status is allowed to change into. */
    public abstract Set<TransactionStatus> allowedNext();

    /** @return true if moving from this status to {@code next} is a legal transition. */
    public boolean canMoveTo(TransactionStatus next) {
        return next != null && allowedNext().contains(next);
    }

    /** SETTLED and CANCELLED are final: nothing can happen after them. */
    public boolean isFinal() {
        return allowedNext().isEmpty();
    }

    /** Business rule: a record may only be edited or deleted before any repayment/return happened. */
    public boolean isEditable() {
        return this == PENDING_CONFIRMATION || this == ACTIVE;
    }
}
