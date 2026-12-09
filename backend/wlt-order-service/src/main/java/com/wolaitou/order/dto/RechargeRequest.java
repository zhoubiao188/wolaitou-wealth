package com.wolaitou.order.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

public record RechargeRequest(
        @NotNull(message = "充值金额不能为空")
        @DecimalMin(value = "1.00", message = "单次充值金额不能低于 1 元")
        @DecimalMax(value = "50000.00", message = "单次充值金额不能超过 50,000 元")
        BigDecimal amount,

        @Pattern(regexp = "ALIPAY|WECHAT", message = "充值渠道仅支持 ALIPAY 或 WECHAT")
        String channel
) {
}
