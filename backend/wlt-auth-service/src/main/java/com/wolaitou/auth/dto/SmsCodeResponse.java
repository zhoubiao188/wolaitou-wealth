package com.wolaitou.auth.dto;

public record SmsCodeResponse(
        int expiresIn,
        String debugCode
) {
}
