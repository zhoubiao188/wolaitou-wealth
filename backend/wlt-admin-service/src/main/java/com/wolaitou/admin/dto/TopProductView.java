package com.wolaitou.admin.dto;

import java.math.BigDecimal;

public record TopProductView(
        Long id,
        String name,
        String bank,
        BigDecimal annualRateMin,
        BigDecimal annualRateMax,
        Integer termDays,
        String status,
        Integer attentionCount,
        Long salesCount
) {
}
