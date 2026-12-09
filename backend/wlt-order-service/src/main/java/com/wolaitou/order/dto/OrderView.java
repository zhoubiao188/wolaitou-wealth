package com.wolaitou.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderView(
        Long id,
        String orderNo,
        Long userId,
        String username,
        Long productId,
        String productName,
        String productImage,
        String bank,
        BigDecimal amount,
        BigDecimal annualRate,
        Integer termDays,
        BigDecimal expectedInterest,
        String status,
        String paymentChannel,
        LocalDateTime paidAt,
        LocalDateTime interestStartAt,
        LocalDateTime maturityAt,
        LocalDateTime cancelledAt,
        LocalDateTime createdAt
) {
}
