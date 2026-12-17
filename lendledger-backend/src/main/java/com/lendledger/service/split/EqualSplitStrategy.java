package com.lendledger.service.split;

import com.lendledger.enums.SplitType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.List;

/** Everybody pays the same: total / number of people. */
@Component
public class EqualSplitStrategy extends AbstractSplitStrategy {

    @Override
    public SplitType getType() {
        return SplitType.EQUAL;
    }

    @Override
    protected List<BigDecimal> rawShares(BigDecimal total, List<SplitPart> parts) {
        BigDecimal each = total.divide(BigDecimal.valueOf(parts.size()), WORK_SCALE, RoundingMode.HALF_UP);
        return Collections.nCopies(parts.size(), each);
    }

    /** Nothing was typed for an equal split. */
    @Override
    protected BigDecimal displayValue(SplitPart part) {
        return null;
    }
}
