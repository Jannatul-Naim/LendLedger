package com.lendledger.service.split;

import com.lendledger.exception.BusinessRuleException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Shared code of all split strategies (ABSTRACTION + the TEMPLATE METHOD pattern).
 * <p>
 * {@link #split} is {@code final} and always runs the same steps:
 * <ol>
 *   <li>common checks (total &gt; 0, at least one person, nobody twice),</li>
 *   <li>{@link #validate} - extra checks of the concrete strategy,</li>
 *   <li>{@link #rawShares} - the exact (unrounded) share of each person,</li>
 *   <li>rounding to whole paisa (2 decimals) so that the shares add up EXACTLY to the total.</li>
 * </ol>
 * Subclasses only write steps 2 and 3.
 */
public abstract class AbstractSplitStrategy implements SplitStrategy {

    /** Scale used for the unrounded in-between values. */
    protected static final int WORK_SCALE = 10;
    protected static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    @Override
    public final List<ShareAmount> split(BigDecimal total, List<SplitPart> parts) {
        if (total == null || total.signum() <= 0) {
            throw new BusinessRuleException("The expense amount must be greater than zero");
        }
        if (parts == null || parts.isEmpty()) {
            throw new BusinessRuleException("Choose at least one person to split with");
        }
        Set<Long> seen = new HashSet<>();
        for (SplitPart part : parts) {
            if (part.userId() == null || !seen.add(part.userId())) {
                throw new BusinessRuleException("Every person can appear only once in a split");
            }
        }

        validate(total, parts);
        List<BigDecimal> raw = rawShares(total, parts);
        List<BigDecimal> rounded = roundToTotal(total, raw);

        List<ShareAmount> result = new ArrayList<>();
        for (int i = 0; i < parts.size(); i++) {
            result.add(new ShareAmount(parts.get(i).userId(), rounded.get(i), displayValue(parts.get(i))));
        }
        return result;
    }

    /** Extra rules of this split type. Default: none. */
    protected void validate(BigDecimal total, List<SplitPart> parts) {
    }

    /** The exact share of every part (may have many decimals). Must add up to {@code total}. */
    protected abstract List<BigDecimal> rawShares(BigDecimal total, List<SplitPart> parts);

    /** The value stored next to the share for display (e.g. "40" for 40 %). Default: the typed value. */
    protected BigDecimal displayValue(SplitPart part) {
        return part.value();
    }

    /** Helper for subclasses: the value must be present and greater than zero. */
    protected static BigDecimal requirePositive(SplitPart part, String what) {
        if (part.value() == null || part.value().signum() <= 0) {
            throw new BusinessRuleException("Every " + what + " must be greater than zero");
        }
        return part.value();
    }

    /**
     * "Largest remainder" rounding: round every share DOWN to 2 decimals, then give the
     * missing paisa one by one to the shares that lost the most by rounding.
     * Example: 100 / 3 = 33.333.. -> 33.34 + 33.33 + 33.33 = 100.00
     */
    static List<BigDecimal> roundToTotal(BigDecimal total, List<BigDecimal> raw) {
        List<BigDecimal> rounded = new ArrayList<>();
        List<Integer> order = new ArrayList<>();
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < raw.size(); i++) {
            BigDecimal down = raw.get(i).setScale(2, RoundingMode.DOWN);
            rounded.add(down);
            sum = sum.add(down);
            order.add(i);
        }
        // biggest rounding loss first; on a tie the earlier person gets the paisa
        order.sort(Comparator.comparing((Integer i) -> raw.get(i).subtract(rounded.get(i))).reversed()
                .thenComparing(i -> i));

        BigDecimal oneCent = new BigDecimal("0.01");
        int missingCents = total.setScale(2, RoundingMode.HALF_UP).subtract(sum).movePointRight(2).intValueExact();
        for (int k = 0; k < missingCents; k++) {
            int index = order.get(k % order.size());
            rounded.set(index, rounded.get(index).add(oneCent));
        }
        return rounded;
    }
}
