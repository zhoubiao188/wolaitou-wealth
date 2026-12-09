package com.wolaitou.order.dto;

import java.math.BigDecimal;

public record WalletBalanceResult(
        BigDecimal balance,
        BigDecimal frozenBalance,
        boolean changed
) {
}
