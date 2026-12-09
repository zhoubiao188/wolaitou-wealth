package com.wolaitou.auth.service;

public record WechatProfile(
        String openid,
        String unionid,
        String nickname,
        String headimgurl
) {
}
