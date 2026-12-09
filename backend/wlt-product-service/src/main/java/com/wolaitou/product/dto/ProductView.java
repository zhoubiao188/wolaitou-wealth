package com.wolaitou.product.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ProductView(
        Long id,
        String code,
        String name,
        String imageUrl,
        String bank,
        BigDecimal annualRateMin,
        BigDecimal annualRateMax,
        String yieldType,
        Integer termDays,
        String termLabel,
        BigDecimal minAmount,
        BigDecimal stepAmount,
        BigDecimal maxAmount,
        String riskLevel,
        String currency,
        String region,
        String redeemable,
        String earlyTermination,
        String purchaseObject,
        LocalDate subscriptionStart,
        LocalDate subscriptionEnd,
        LocalDate interestStart,
        LocalDate maturityDate,
        Integer attentionCount,
        Long salesCount,
        Boolean featured,
        String status,
        String description,
        LocalDateTime createdAt
) {
}
