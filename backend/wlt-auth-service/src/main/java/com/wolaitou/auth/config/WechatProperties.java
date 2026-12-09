package com.wolaitou.auth.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

@Getter
@Setter
@ConfigurationProperties(prefix = "wlt.wechat")
public class WechatProperties {

    private boolean enabled = false;
    private String appId;
    private String appSecret;
    /**
     * 微信开放平台网站应用回调地址，需要是公网可访问地址，并在开放平台配置授权回调域。
     */
    private String callbackUrl;
    /**
     * 微信授权完成后跳转的前端页面，例如 http://localhost:5173/login
     */
    private String frontendRedirectUrl = "http://localhost:5173/login";
    private String scope = "snsapi_login";

    public void validate() {
        if (!enabled) {
            return;
        }
        if (!StringUtils.hasText(appId) || !StringUtils.hasText(appSecret)) {
            throw new IllegalStateException("微信登录已启用，但未配置 WECHAT_APP_ID / WECHAT_APP_SECRET");
        }
        if (!StringUtils.hasText(callbackUrl)) {
            throw new IllegalStateException("微信登录已启用，但未配置 WECHAT_CALLBACK_URL");
        }
    }
}
