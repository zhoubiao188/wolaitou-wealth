package com.wolaitou.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RechargeView(
        String rechargeNo,
        BigDecimal amount,
        String status,
        String paymentNo,
        LocalDateTime createdAt
) {
}
