package com.wolaitou.order.dto;

import java.math.BigDecimal;

public record WalletCreditRequest(
        BigDecimal amount,
        String referenceNo,
        String remark
) {
}
