package com.wolaitou.order.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AdminWithdrawalView(
        Long id,
        String withdrawalNo,
        Long userId,
        String username,
        BigDecimal amount,
        String channel,
        String account,
        String realName,
        String mode,
        String status,
        String reviewerName,
        String reviewRemark,
        LocalDateTime reviewedAt,
        String transferNo,
        String transferBillNo,
        String packageInfo,
        String failReason,
        LocalDateTime transferRequestedAt,
        Integer retryCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
