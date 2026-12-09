package com.wolaitou.user.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 提现冻结 / 解冻 / 结算请求。referenceNo 全局唯一，保证回调重试幂等。
 */
public record WalletHoldRequest(
        @NotNull(message = "金额不能为空")
        @DecimalMin(value = "0.01", message = "金额必须大于 0")
        BigDecimal amount,

        @NotBlank(message = "业务流水号不能为空")
        @Size(max = 64, message = "业务流水号不能超过 64 个字符")
        String referenceNo,

        String remark
) {
}
