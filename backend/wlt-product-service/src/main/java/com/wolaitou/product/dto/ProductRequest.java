package com.wolaitou.product.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProductRequest(
        @Size(max = 32, message = "产品编码过长")
        String code,

        @NotBlank(message = "产品名称不能为空")
        @Size(max = 128, message = "产品名称过长")
        String name,

        @Size(max = 512, message = "图片地址过长")
        String imageUrl,

        @NotBlank(message = "发行银行不能为空")
        @Size(max = 64, message = "银行名称过长")
        String bank,

        @NotNull(message = "最低年化收益率不能为空")
        @DecimalMin(value = "0.00", message = "年化收益率不能为负数")
        @DecimalMax(value = "100.00", message = "年化收益率不能超过 100%")
        BigDecimal annualRateMin,

        @DecimalMin(value = "0.00", message = "年化收益率不能为负数")
        @DecimalMax(value = "100.00", message = "年化收益率不能超过 100%")
        BigDecimal annualRateMax,

        @Size(max = 64, message = "收益类型过长")
        String yieldType,

        @NotNull(message = "产品期限不能为空")
        @Min(value = 1, message = "产品期限至少 1 天")
        @Max(value = 3650, message = "产品期限不能超过 3650 天")
        Integer termDays,

        @Size(max = 32, message = "期限文案过长")
        String termLabel,

        @NotNull(message = "起投金额不能为空")
        @DecimalMin(value = "0.01", message = "起投金额必须大于 0")
        BigDecimal minAmount,

        @NotNull(message = "递增金额不能为空")
        @DecimalMin(value = "0.01", message = "递增金额必须大于 0")
        BigDecimal stepAmount,

        @DecimalMin(value = "0.01", message = "最高金额必须大于 0")
        BigDecimal maxAmount,

        @Size(max = 32, message = "风险等级过长")
        String riskLevel,

        @Size(max = 16, message = "币种过长")
        String currency,

        @Size(max = 32, message = "发行地区过长")
        String region,

        @Size(max = 16, message = "赎回标识过长")
        String redeemable,

        @Size(max = 16, message = "提前终止标识过长")
        String earlyTermination,

        @Size(max = 32, message = "发行对象过长")
        String purchaseObject,

        LocalDate subscriptionStart,
        LocalDate subscriptionEnd,
        LocalDate interestStart,
        LocalDate maturityDate,

        Boolean featured,
        String status,
        String description
) {
}
