package com.wolaitou.user.dto;

public record WechatUserRequest(
        String openid,
        String unionid,
        String nickname,
        String avatar
) {
}
