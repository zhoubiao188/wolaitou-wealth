package com.wolaitou.product.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 创建订单时使用的产品快照，避免订单服务跨库读取产品表。
 */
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
