package com.lendledger.service.split;

import java.math.BigDecimal;

/**
 * Result of a split: how much one person has to pay.
 *
 * @param amount     the share in Taka (2 decimals)
 * @param splitValue the value the user typed (percent, weight or exact amount), kept for display
 */
public record ShareAmount(Long userId, BigDecimal amount, BigDecimal splitValue) {
}
