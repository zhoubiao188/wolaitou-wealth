package com.wolaitou.auth.dto;

public record WechatAuthorizeResponse(
        String url,
        String state
) {
}
