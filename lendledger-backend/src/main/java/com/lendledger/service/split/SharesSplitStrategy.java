package com.lendledger.service.split;

import com.lendledger.enums.SplitType;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Split by weights: 2 : 1 : 1 means the first person pays half, the others a quarter each.
 * share = total * weight / (sum of all weights)
 */
@Component
public class SharesSplitStrategy extends AbstractSplitStrategy {

    @Override
    public SplitType getType() {
        return SplitType.SHARES;
    }

    @Override
    protected void validate(BigDecimal total, List<SplitPart> parts) {
        parts.forEach(p -> requirePositive(p, "share weight"));
    }

    @Override
    protected List<BigDecimal> rawShares(BigDecimal total, List<SplitPart> parts) {
        BigDecimal totalWeight = parts.stream().map(SplitPart::value).reduce(BigDecimal.ZERO, BigDecimal::add);
        return parts.stream()
                .map(p -> total.multiply(p.value()).divide(totalWeight, WORK_SCALE, RoundingMode.HALF_UP))
                .toList();
    }
}
