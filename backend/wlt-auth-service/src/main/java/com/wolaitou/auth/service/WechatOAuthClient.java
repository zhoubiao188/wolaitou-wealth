package com.wolaitou.auth.service;

import com.wolaitou.auth.config.WechatProperties;
import com.wolaitou.common.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Slf4j
@Component
public class WechatOAuthClient {

    private static final String AUTHORIZE_URL = "https://open.weixin.qq.com/connect/qrconnect";
    private static final String ACCESS_TOKEN_URL = "https://api.weixin.qq.com/sns/oauth2/access_token";
    private static final String USER_INFO_URL = "https://api.weixin.qq.com/sns/userinfo";

    private final WechatProperties properties;
    private final RestClient restClient;

    public WechatOAuthClient(WechatProperties properties, RestClient.Builder restClientBuilder) {
        this.properties = properties;
        this.restClient = restClientBuilder.build();
    }

    public String buildAuthorizeUrl(String state) {
        String callback = URLEncoder.encode(properties.getCallbackUrl(), StandardCharsets.UTF_8);
        return AUTHORIZE_URL
                + "?appid=" + properties.getAppId()
                + "&redirect_uri=" + callback
                + "&response_type=code"
                + "&scope=" + properties.getScope()
                + "&state=" + state
                + "#wechat_redirect";
    }

    @SuppressWarnings("unchecked")
    public WechatProfile exchange(String code) {
        URI tokenUri = UriComponentsBuilder.fromHttpUrl(ACCESS_TOKEN_URL)
                .queryParam("appid", properties.getAppId())
                .queryParam("secret", properties.getAppSecret())
                .queryParam("code", code)
                .queryParam("grant_type", "authorization_code")
                .build()
                .encode()
                .toUri();
        Map<String, Object> token;
        try {
            token = restClient.get().uri(tokenUri).retrieve().body(Map.class);
        } catch (RestClientResponseException ex) {
            log.error("微信 access_token 请求失败: {}", ex.getResponseBodyAsString());
            throw new BusinessException(502, "微信授权失败，请稍后重试");
        }
        if (token == null || token.get("errcode") != null) {
            String message = token == null ? "空响应" : String.valueOf(token.get("errmsg"));
            log.warn("微信授权失败: {}", message);
            throw new BusinessException(502, "微信授权失败：" + message);
        }
        String accessToken = String.valueOf(token.get("access_token"));
        String openid = String.valueOf(token.get("openid"));
        String unionid = token.get("unionid") == null ? null : String.valueOf(token.get("unionid"));
        if (!StringUtils.hasText(accessToken) || !StringUtils.hasText(openid)) {
            throw new BusinessException(502, "微信授权返回数据不完整");
        }

        URI userInfoUri = UriComponentsBuilder.fromHttpUrl(USER_INFO_URL)
                .queryParam("access_token", accessToken)
                .queryParam("openid", openid)
                .queryParam("lang", "zh_CN")
                .build()
                .encode()
                .toUri();
        Map<String, Object> userInfo;
        try {
            userInfo = restClient.get().uri(userInfoUri).retrieve().body(Map.class);
        } catch (RestClientResponseException ex) {
            log.warn("微信用户信息请求失败: {}", ex.getResponseBodyAsString());
            userInfo = Map.of();
        }
        String nickname = userInfo.get("nickname") == null ? null : String.valueOf(userInfo.get("nickname"));
        String headimgurl = userInfo.get("headimgurl") == null ? null : String.valueOf(userInfo.get("headimgurl"));
        return new WechatProfile(openid, unionid, nickname, headimgurl);
    }
}
