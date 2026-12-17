package com.lendledger.service.split;

import java.math.BigDecimal;

/**
 * Input for a split: one person and their value.
 * What "value" means depends on the split type (nothing / Taka / percent / weight).
 */
public record SplitPart(Long userId, BigDecimal value) {
}
