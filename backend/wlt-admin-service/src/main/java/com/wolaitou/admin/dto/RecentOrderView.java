package com.wolaitou.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record RecentOrderView(
        Long id,
        String orderNo,
        String username,
        String productName,
        BigDecimal amount,
        String status,
        LocalDateTime createdAt
) {
}
