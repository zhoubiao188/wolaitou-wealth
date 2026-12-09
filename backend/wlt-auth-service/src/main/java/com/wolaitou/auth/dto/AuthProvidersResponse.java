package com.wolaitou.auth.dto;

public record AuthProvidersResponse(
        boolean smsLogin,
        boolean wechatLogin,
        String smsProvider
) {
}
