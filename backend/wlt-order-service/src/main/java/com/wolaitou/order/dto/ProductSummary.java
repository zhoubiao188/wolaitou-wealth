package com.wolaitou.order.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProductSummary(
        Long id,
        String code,
        String name,
        String imageUrl,
        String bank,
        BigDecimal annualRateMin,
        BigDecimal annualRateMax,
        Integer termDays,
        BigDecimal minAmount,
        BigDecimal stepAmount,
        BigDecimal maxAmount,
        String status,
        LocalDate interestStart,
        LocalDate maturityDate
) {
}
