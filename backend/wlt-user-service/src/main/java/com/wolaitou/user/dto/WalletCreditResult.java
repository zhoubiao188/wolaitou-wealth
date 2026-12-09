package com.wolaitou.user.dto;

import java.math.BigDecimal;

public record WalletCreditResult(
        BigDecimal balance,
        boolean credited
) {
}
