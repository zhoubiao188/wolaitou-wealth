package com.wolaitou.auth.dto;

public record WechatUserRequest(
        String openid,
        String unionid,
        String nickname,
        String avatar
) {
}
