package com.wolaitou.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record WithdrawalView(
        String withdrawalNo,
        BigDecimal amount,
        String channel,
        String accountMasked,
        String status,
        String reviewRemark,
        String failReason,
        boolean mock,
        LocalDateTime createdAt,
        LocalDateTime reviewedAt
) {
}
