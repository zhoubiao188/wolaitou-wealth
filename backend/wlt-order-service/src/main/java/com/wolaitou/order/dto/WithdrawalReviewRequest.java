package com.wolaitou.order.dto;

import jakarta.validation.constraints.Size;

public record WithdrawalReviewRequest(
        @Size(max = 255, message = "审核备注不能超过 255 个字符")
        String remark
) {
}
