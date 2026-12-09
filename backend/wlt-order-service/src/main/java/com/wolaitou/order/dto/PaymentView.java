package com.wolaitou.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentView(
        String paymentNo,
        String orderNo,
        BigDecimal amount,
        String channel,
        String status,
        String orderStatus,
        String bizType,
        String qrPayload,
        String qrCode,
        String provider,
        boolean sandbox,
        LocalDateTime expiresAt,
        LocalDateTime paidAt
) {
}
