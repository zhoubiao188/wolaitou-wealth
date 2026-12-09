package com.wolaitou.auth.service;

import com.wolaitou.auth.client.UserAccountClient;
import com.wolaitou.auth.config.WechatProperties;
import com.wolaitou.auth.dto.AuthProvidersResponse;
import com.wolaitou.auth.dto.AuthResponse;
import com.wolaitou.auth.dto.CreateUserRequest;
import com.wolaitou.auth.dto.LoginRequest;
import com.wolaitou.auth.dto.PhoneRegisterRequest;
import com.wolaitou.auth.dto.RegisterRequest;
import com.wolaitou.auth.dto.SmsLoginRequest;
import com.wolaitou.auth.dto.ResetPasswordRequest;
import com.wolaitou.auth.dto.SmsCodeResponse;
import com.wolaitou.auth.dto.UpdatePasswordRequest;
import com.wolaitou.auth.dto.UserAccount;
import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.common.exception.BusinessException;
import feign.FeignException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.concurrent.ThreadLocalRandom;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserAccountClient userAccountClient;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final SmsCodeService smsCodeService;
    private final WechatProperties wechatProperties;

    public AuthService(UserAccountClient userAccountClient,
                       PasswordEncoder passwordEncoder,
                       TokenService tokenService,
                       SmsCodeService smsCodeService,
                       WechatProperties wechatProperties) {
        this.userAccountClient = userAccountClient;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.smsCodeService = smsCodeService;
        this.wechatProperties = wechatProperties;
    }

    public AuthResponse login(LoginRequest request) {
        String identifier = request.username().trim();
        UserAccount account = findByIdentifier(identifier);
        if (account == null) {
            throw BusinessException.badRequest("用户名或密码不正确");
        }
        if (account.status() != null && account.status() == 1) {
            throw BusinessException.forbidden("账户已被冻结，请联系管理员");
        }
        if (!passwordEncoder.matches(request.password(), account.password())) {
            throw BusinessException.badRequest("用户名或密码不正确");
        }
        try {
            userAccountClient.markLogin(account.id());
        } catch (Exception ex) {
            log.warn("更新登录时间失败 userId={}: {}", account.id(), ex.getMessage());
        }
        return tokenService.issue(account);
    }

    public AuthResponse loginBySms(SmsLoginRequest request) {
        if (!smsCodeService.verify(request.phone(), request.code())) {
            throw BusinessException.badRequest("验证码错误或已过期");
        }
        UserAccount account = data(userAccountClient.byPhone(request.phone()));
        if (account == null) {
            throw BusinessException.notFound("该手机号尚未注册，请先注册");
        }
        if (account.status() != null && account.status() == 1) {
            throw BusinessException.forbidden("账户已被冻结，请联系管理员");
        }
        try {
            userAccountClient.markLogin(account.id());
        } catch (Exception ex) {
            log.warn("更新登录时间失败 userId={}: {}", account.id(), ex.getMessage());
        }
        return tokenService.issue(account);
    }

    public AuthResponse registerByPhone(PhoneRegisterRequest request) {
        if (!smsCodeService.verify(request.phone(), request.code())) {
            throw BusinessException.badRequest("验证码错误或已过期");
        }
        if (data(userAccountClient.byPhone(request.phone())) != null) {
            throw BusinessException.conflict("该手机号已被注册");
        }
        String username = generatePhoneUsername(request.phone());
        try {
            UserAccount account = data(userAccountClient.create(new CreateUserRequest(
                    username,
                    request.password(),
                    null,
                    request.phone()
            )));
            if (account == null) {
                throw new BusinessException(502, "注册失败，请稍后重试");
            }
            return tokenService.issue(account);
        } catch (FeignException ex) {
            if (ex.status() == 409) {
                throw BusinessException.conflict("该手机号已被注册");
            }
            throw ex;
        }
    }

    public AuthProvidersResponse providers() {
        return new AuthProvidersResponse(true, wechatProperties.isEnabled(), smsCodeService.provider());
    }

    public AuthResponse register(RegisterRequest request) {
        if (!smsCodeService.verify(request.phone(), request.code())) {
            throw BusinessException.badRequest("验证码错误或已过期");
        }
        if (data(userAccountClient.byUsername(request.username().trim())) != null) {
            throw BusinessException.conflict("该用户名已被使用");
        }
        if (data(userAccountClient.byPhone(request.phone())) != null) {
            throw BusinessException.conflict("该手机号已被注册");
        }
        try {
            UserAccount account = data(userAccountClient.create(new CreateUserRequest(
                    request.username().trim(),
                    request.password(),
                    StringUtils.hasText(request.email()) ? request.email().trim() : null,
                    request.phone()
            )));
            if (account == null) {
                throw new BusinessException(502, "注册失败，请稍后重试");
            }
            return tokenService.issue(account);
        } catch (FeignException ex) {
            if (ex.status() == 409) {
                throw BusinessException.conflict("用户名或手机号已被使用");
            }
            throw ex;
        }
    }

    public SmsCodeResponse sendCode(String phone) {
        SmsCodeService.SmsCodeIssue issue = smsCodeService.issue(phone);
        return new SmsCodeResponse(issue.expiresIn(), smsCodeService.isExposeCode() ? issue.code() : null);
    }

    public void resetPassword(ResetPasswordRequest request) {
        if (!smsCodeService.verify(request.phone(), request.code())) {
            throw BusinessException.badRequest("验证码错误或已过期");
        }
        UserAccount account = data(userAccountClient.byPhone(request.phone()));
        if (account == null) {
            throw BusinessException.notFound("该手机号尚未注册");
        }
        userAccountClient.updatePassword(account.id(), new UpdatePasswordRequest(request.newPassword()));
    }

    private String generatePhoneUsername(String phone) {
        String base = "用户" + phone.substring(phone.length() - 4);
        for (int attempt = 0; attempt < 20; attempt++) {
            String candidate = attempt == 0
                    ? base
                    : base + ThreadLocalRandom.current().nextInt(1000, 10000);
            if (data(userAccountClient.byUsername(candidate)) == null) {
                return candidate;
            }
        }
        return "user_" + phone;
    }

    private UserAccount findByIdentifier(String identifier) {
        UserAccount account = data(userAccountClient.byUsername(identifier));
        if (account == null && identifier.matches("^1[3-9]\\d{9}$")) {
            account = data(userAccountClient.byPhone(identifier));
        }
        return account;
    }

    private UserAccount data(ApiResponse<UserAccount> response) {
        if (response == null) {
            throw new BusinessException(502, "用户服务返回异常");
        }
        return response.data();
    }
}
