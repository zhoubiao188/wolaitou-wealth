package com.wolaitou.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record WechatExchangeRequest(
        @NotBlank(message = "ticket 不能为空")
        String ticket
) {
}
