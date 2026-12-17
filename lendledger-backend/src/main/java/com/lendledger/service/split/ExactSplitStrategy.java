package com.lendledger.service.split;

import com.lendledger.enums.SplitType;
import com.lendledger.exception.BusinessRuleException;
import com.lendledger.util.DisplayFormat;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/** The user types the exact amount of every person; the amounts must add up to the total. */
@Component
public class ExactSplitStrategy extends AbstractSplitStrategy {

    @Override
    public SplitType getType() {
        return SplitType.EXACT;
    }

    @Override
    protected void validate(BigDecimal total, List<SplitPart> parts) {
        BigDecimal sum = BigDecimal.ZERO;
        for (SplitPart part : parts) {
            BigDecimal value = requirePositive(part, "amount");
            if (value.stripTrailingZeros().scale() > 2) {
                throw new BusinessRuleException("Amounts can have at most 2 decimals");
            }
            sum = sum.add(value);
        }
        if (sum.compareTo(total) != 0) {
            throw new BusinessRuleException("The amounts add up to " + DisplayFormat.taka(sum)
                    + " but the expense is " + DisplayFormat.taka(total));
        }
    }

    @Override
    protected List<BigDecimal> rawShares(BigDecimal total, List<SplitPart> parts) {
        return parts.stream().map(SplitPart::value).toList();
    }
}
