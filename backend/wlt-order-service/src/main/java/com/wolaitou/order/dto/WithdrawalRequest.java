package com.wolaitou.order.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record WithdrawalRequest(
        @NotNull(message = "提现金额不能为空")
        @DecimalMin(value = "1.00", message = "单次提现金额不能低于 1 元")
        @DecimalMax(value = "50000.00", message = "单次提现金额不能超过 50,000 元")
        BigDecimal amount,

        @NotBlank(message = "提现渠道不能为空")
        String channel,

        @Size(max = 128, message = "支付宝账号不能超过 128 个字符")
        String account,

        @Size(max = 64, message = "真实姓名不能超过 64 个字符")
        String realName
) {
}
