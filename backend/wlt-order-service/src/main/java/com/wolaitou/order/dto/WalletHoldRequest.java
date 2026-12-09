package com.wolaitou.order.dto;

import java.math.BigDecimal;

public record WalletHoldRequest(
        BigDecimal amount,
        String referenceNo,
        String remark
) {
}
