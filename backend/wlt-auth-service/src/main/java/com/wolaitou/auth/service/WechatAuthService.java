package com.wolaitou.auth.service;

import com.wolaitou.auth.client.UserAccountClient;
import com.wolaitou.auth.config.WechatProperties;
import com.wolaitou.auth.dto.AuthResponse;
import com.wolaitou.auth.dto.UserAccount;
import com.wolaitou.auth.dto.WechatAuthorizeResponse;
import com.wolaitou.auth.dto.WechatUserRequest;
import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.common.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 微信开放平台网站应用扫码登录。
 * state 与一次性 ticket 存储在单机内存，多实例部署时应替换为 Redis。
 */
@Service
public class WechatAuthService {

    private static final Logger log = LoggerFactory.getLogger(WechatAuthService.class);
    private static final Duration STATE_TTL = Duration.ofMinutes(10);
    private static final Duration TICKET_TTL = Duration.ofMinutes(2);

    private final WechatProperties properties;
    private final WechatOAuthClient wechatOAuthClient;
    private final UserAccountClient userAccountClient;
    private final TokenService tokenService;

    private final Map<String, Instant> states = new ConcurrentHashMap<>();
    private final Map<String, TicketEntry> tickets = new ConcurrentHashMap<>();

    public WechatAuthService(WechatProperties properties,
                             WechatOAuthClient wechatOAuthClient,
                             UserAccountClient userAccountClient,
                             TokenService tokenService) {
        this.properties = properties;
        this.wechatOAuthClient = wechatOAuthClient;
        this.userAccountClient = userAccountClient;
        this.tokenService = tokenService;
        properties.validate();
    }

    public WechatAuthorizeResponse authorizeUrl() {
        if (!properties.isEnabled()) {
            throw new BusinessException(503, "微信登录尚未配置");
        }
        purgeExpired();
        String state = UUID.randomUUID().toString().replace("-", "");
        states.put(state, Instant.now().plus(STATE_TTL));
        return new WechatAuthorizeResponse(wechatOAuthClient.buildAuthorizeUrl(state), state);
    }

    public String handleCallback(String code, String state) {
        Instant stateExpire = state == null ? null : states.remove(state);
        if (stateExpire == null || stateExpire.isBefore(Instant.now())) {
            return redirect("wechatError", "微信登录状态已过期，请重新发起登录");
        }
        if (!StringUtils.hasText(code)) {
            return redirect("wechatError", "微信授权失败，未获取到 code");
        }
        try {
            WechatProfile profile = wechatOAuthClient.exchange(code);
            UserAccount account = data(userAccountClient.byWechat(profile.openid()));
            if (account == null) {
                account = data(userAccountClient.createWechat(new WechatUserRequest(
                        profile.openid(),
                        profile.unionid(),
                        profile.nickname(),
                        profile.headimgurl()
                )));
            }
            if (account == null) {
                return redirect("wechatError", "微信用户创建失败，请稍后重试");
            }
            if (account.status() != null && account.status() == 1) {
                return redirect("wechatError", "账户已被冻结，请联系管理员");
            }
            try {
                userAccountClient.markLogin(account.id());
            } catch (Exception ex) {
                log.warn("微信登录更新登录时间失败 userId={}: {}", account.id(), ex.getMessage());
            }
            AuthResponse authResponse = tokenService.issue(account);
            String ticket = UUID.randomUUID().toString().replace("-", "");
            tickets.put(ticket, new TicketEntry(authResponse, Instant.now().plus(TICKET_TTL)));
            return redirect("wechatTicket", ticket);
        } catch (BusinessException ex) {
            log.warn("微信登录失败: {}", ex.getMessage());
            return redirect("wechatError", ex.getMessage());
        } catch (Exception ex) {
            log.error("微信登录异常", ex);
            return redirect("wechatError", "微信登录异常，请稍后重试");
        }
    }

    public AuthResponse exchangeTicket(String ticket) {
        TicketEntry entry = tickets.remove(ticket);
        if (entry == null || entry.expireAt().isBefore(Instant.now())) {
            throw BusinessException.badRequest("微信登录票据无效或已过期");
        }
        return entry.authResponse();
    }

    private String redirect(String key, String value) {
        return UriComponentsBuilder.fromHttpUrl(properties.getFrontendRedirectUrl())
                .queryParam(key, value == null ? "" : value)
                .build()
                .encode(StandardCharsets.UTF_8)
                .toUriString();
    }

    private void purgeExpired() {
        Instant now = Instant.now();
        states.entrySet().removeIf(entry -> entry.getValue().isBefore(now));
        tickets.entrySet().removeIf(entry -> entry.getValue().expireAt().isBefore(now));
    }

    private UserAccount data(ApiResponse<UserAccount> response) {
        if (response == null) {
            throw new BusinessException(502, "用户服务返回异常");
        }
        return response.data();
    }

    private record TicketEntry(AuthResponse authResponse, Instant expireAt) {
    }
}
