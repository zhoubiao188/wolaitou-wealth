package com.wolaitou.order.dto;

import java.math.BigDecimal;

public record OrderSummary(
        BigDecimal totalInvested,
        BigDecimal expectedInterest,
        long totalOrders,
        long pendingOrders,
        long activeOrders,
        long completedOrders
) {
}
