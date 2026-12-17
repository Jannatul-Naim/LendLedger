package com.lendledger.service.split;

import com.lendledger.enums.SplitType;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Finds the right {@link SplitStrategy} for a {@link SplitType}.
 * Spring injects every SplitStrategy bean; we index them by their type once at start-up.
 */
@Component
public class SplitStrategyResolver {

    private final Map<SplitType, SplitStrategy> strategies = new EnumMap<>(SplitType.class);

    public SplitStrategyResolver(List<SplitStrategy> allStrategies) {
        for (SplitStrategy strategy : allStrategies) {
            strategies.put(strategy.getType(), strategy);
        }
    }

    public SplitStrategy resolve(SplitType type) {
        SplitStrategy strategy = strategies.get(type);
        if (strategy == null) {
            throw new IllegalStateException("No split strategy for " + type);
        }
        return strategy;
    }
}
