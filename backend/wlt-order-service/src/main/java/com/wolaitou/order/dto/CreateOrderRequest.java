package com.wolaitou.order.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateOrderRequest(
        @NotNull(message = "产品不能为空")
        Long productId,

        @NotNull(message = "购买金额不能为空")
        @DecimalMin(value = "0.01", message = "购买金额必须大于 0")
        BigDecimal amount
) {
}
