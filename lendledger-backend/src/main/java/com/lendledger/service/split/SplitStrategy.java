package com.lendledger.service.split;

import com.lendledger.enums.SplitType;

import java.math.BigDecimal;
import java.util.List;

/**
 * STRATEGY PATTERN: one interface, one class per way of splitting a group expense.
 * <p>
 * The expense service does not contain any "if EQUAL ... else if PERCENTAGE ..." code:
 * it asks {@link SplitStrategyResolver} for the strategy of the chosen {@link SplitType}
 * and calls {@link #split}. A new split type = one new class.
 */
public interface SplitStrategy {

    /** Which split type this strategy handles. */
    SplitType getType();

    /**
     * Divide {@code total} between the parts.
     *
     * @return one share per part, in the same order; the shares always add up to exactly {@code total}
     * @throws com.lendledger.exception.BusinessRuleException if the values do not fit the rules
     */
    List<ShareAmount> split(BigDecimal total, List<SplitPart> parts);
}
