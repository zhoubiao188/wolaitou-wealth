package com.wolaitou.user.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record WalletCreditRequest(
        @NotNull(message = "入账金额不能为空")
        @DecimalMin(value = "0.01", message = "入账金额必须大于 0")
        BigDecimal amount,

        @NotBlank(message = "业务流水号不能为空")
        String referenceNo,

        String remark
) {
}
