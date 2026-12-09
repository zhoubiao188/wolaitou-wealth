package com.wolaitou.order.dto;

import java.math.BigDecimal;

public record WalletCreditResult(
        BigDecimal balance,
        boolean credited
) {
}
