package com.lendledger.service.split;

import com.lendledger.enums.SplitType;
import com.lendledger.exception.BusinessRuleException;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/** Every person pays a percentage of the total; the percentages must add up to 100. */
@Component
public class PercentageSplitStrategy extends AbstractSplitStrategy {

    @Override
    public SplitType getType() {
        return SplitType.PERCENTAGE;
    }

    @Override
    protected void validate(BigDecimal total, List<SplitPart> parts) {
        BigDecimal sum = BigDecimal.ZERO;
        for (SplitPart part : parts) {
            sum = sum.add(requirePositive(part, "percentage"));
        }
        if (sum.compareTo(HUNDRED) != 0) {
            throw new BusinessRuleException("The percentages add up to " + sum.stripTrailingZeros().toPlainString()
                    + " % - they must add up to 100 %");
        }
    }

    @Override
    protected List<BigDecimal> rawShares(BigDecimal total, List<SplitPart> parts) {
        return parts.stream()
                .map(p -> total.multiply(p.value()).divide(HUNDRED, WORK_SCALE, RoundingMode.HALF_UP))
                .toList();
    }
}
