package com.lendledger.service.split;

import com.lendledger.enums.SplitType;
import com.lendledger.exception.BusinessRuleException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * The four split strategies (Strategy pattern) and the shared rounding rule.
 */
class SplitStrategyTest {

    private final SplitStrategyResolver resolver = new SplitStrategyResolver(List.of(
            new EqualSplitStrategy(), new ExactSplitStrategy(),
            new PercentageSplitStrategy(), new SharesSplitStrategy()));

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private static List<BigDecimal> amounts(List<ShareAmount> shares) {
        return shares.stream().map(ShareAmount::amount).toList();
    }

    private static BigDecimal sum(List<ShareAmount> shares) {
        return shares.stream().map(ShareAmount::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void resolverFindsAStrategyForEveryType() {
        for (SplitType type : SplitType.values()) {
            assertEquals(type, resolver.resolve(type).getType());
        }
        assertSame(resolver.resolve(SplitType.EQUAL), resolver.resolve(SplitType.EQUAL));
    }

    @Test
    void equalSplitGivesTheLeftoverPaisaToTheFirstPeople() {
        List<ShareAmount> shares = resolver.resolve(SplitType.EQUAL).split(bd("100"),
                List.of(new SplitPart(1L, null), new SplitPart(2L, null), new SplitPart(3L, null)));

        assertEquals(List.of(bd("33.34"), bd("33.33"), bd("33.33")), amounts(shares));
        assertEquals(0, sum(shares).compareTo(bd("100")));
    }

    @Test
    void equalSplitOfTwoPaisaBetweenThree() {
        List<ShareAmount> shares = resolver.resolve(SplitType.EQUAL).split(bd("0.02"),
                List.of(new SplitPart(1L, null), new SplitPart(2L, null), new SplitPart(3L, null)));
        assertEquals(List.of(bd("0.01"), bd("0.01"), bd("0.00")), amounts(shares));
    }

    @Test
    void exactSplitKeepsTheTypedAmounts() {
        List<ShareAmount> shares = resolver.resolve(SplitType.EXACT).split(bd("2400"),
                List.of(new SplitPart(1L, bd("1000")), new SplitPart(2L, bd("600")), new SplitPart(3L, bd("800"))));
        assertEquals(List.of(bd("1000.00"), bd("600.00"), bd("800.00")), amounts(shares));
        assertEquals(bd("600"), shares.get(1).splitValue());
    }

    @Test
    void exactSplitMustAddUpToTheTotal() {
        SplitStrategy exact = resolver.resolve(SplitType.EXACT);
        List<SplitPart> parts = List.of(new SplitPart(1L, bd("1000")), new SplitPart(2L, bd("600")));
        assertThrows(BusinessRuleException.class, () -> exact.split(bd("2400"), parts));
    }

    @Test
    void percentageSplitRoundsAndStillAddsUp() {
        List<ShareAmount> shares = resolver.resolve(SplitType.PERCENTAGE).split(bd("1000"),
                List.of(new SplitPart(1L, bd("33.33")), new SplitPart(2L, bd("33.33")),
                        new SplitPart(3L, bd("33.34"))));
        assertEquals(List.of(bd("333.30"), bd("333.30"), bd("333.40")), amounts(shares));
        assertEquals(bd("33.34"), shares.get(2).splitValue());
    }

    @Test
    void percentagesMustAddUpTo100() {
        SplitStrategy percentage = resolver.resolve(SplitType.PERCENTAGE);
        List<SplitPart> parts = List.of(new SplitPart(1L, bd("50")), new SplitPart(2L, bd("40")));
        assertThrows(BusinessRuleException.class, () -> percentage.split(bd("100"), parts));
    }

    @Test
    void sharesSplitUsesWeights() {
        // 2 adults and 1 child: 2 : 2 : 1
        List<ShareAmount> shares = resolver.resolve(SplitType.SHARES).split(bd("500"),
                List.of(new SplitPart(1L, bd("2")), new SplitPart(2L, bd("2")), new SplitPart(3L, bd("1"))));
        assertEquals(List.of(bd("200.00"), bd("200.00"), bd("100.00")), amounts(shares));
    }

    @Test
    void sharesMustBePositive() {
        SplitStrategy weights = resolver.resolve(SplitType.SHARES);
        List<SplitPart> parts = List.of(new SplitPart(1L, bd("2")), new SplitPart(2L, BigDecimal.ZERO));
        assertThrows(BusinessRuleException.class, () -> weights.split(bd("100"), parts));
    }

    @Test
    void commonChecksApplyToEveryStrategy() {
        SplitStrategy equal = resolver.resolve(SplitType.EQUAL);
        List<SplitPart> twice = List.of(new SplitPart(1L, null), new SplitPart(1L, null));
        List<SplitPart> one = List.of(new SplitPart(1L, null));

        assertThrows(BusinessRuleException.class, () -> equal.split(bd("100"), twice));
        assertThrows(BusinessRuleException.class, () -> equal.split(bd("100"), List.of()));
        assertThrows(BusinessRuleException.class, () -> equal.split(BigDecimal.ZERO, one));
    }
}
