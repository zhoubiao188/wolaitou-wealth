package com.wolaitou.auth.controller;

import com.wolaitou.auth.dto.AuthProvidersResponse;
import com.wolaitou.auth.dto.AuthResponse;
import com.wolaitou.auth.dto.LoginRequest;
import com.wolaitou.auth.dto.PhoneRegisterRequest;
import com.wolaitou.auth.dto.RegisterRequest;
import com.wolaitou.auth.dto.ResetPasswordRequest;
import com.wolaitou.auth.dto.SmsCodeRequest;
import com.wolaitou.auth.dto.SmsCodeResponse;
import com.wolaitou.auth.dto.SmsLoginRequest;
import com.wolaitou.auth.dto.WechatAuthorizeResponse;
import com.wolaitou.auth.dto.WechatExchangeRequest;
import com.wolaitou.auth.service.AuthService;
import com.wolaitou.auth.service.WechatAuthService;
import com.wolaitou.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final WechatAuthService wechatAuthService;

    public AuthController(AuthService authService, WechatAuthService wechatAuthService) {
        this.authService = authService;
        this.wechatAuthService = wechatAuthService;
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok(authService.register(request));
    }

    @PostMapping("/login/sms")
    public ApiResponse<AuthResponse> loginBySms(@Valid @RequestBody SmsLoginRequest request) {
        return ApiResponse.ok(authService.loginBySms(request));
    }

    @PostMapping("/register/phone")
    public ApiResponse<AuthResponse> registerByPhone(@Valid @RequestBody PhoneRegisterRequest request) {
        return ApiResponse.ok(authService.registerByPhone(request));
    }

    @GetMapping("/providers")
    public ApiResponse<AuthProvidersResponse> providers() {
        return ApiResponse.ok(authService.providers());
    }

    @PostMapping("/sms-code")
    public ApiResponse<SmsCodeResponse> smsCode(@Valid @RequestBody SmsCodeRequest request) {
        return ApiResponse.ok(authService.sendCode(request.phone()));
    }

    @GetMapping("/wechat/authorize-url")
    public ApiResponse<WechatAuthorizeResponse> wechatAuthorizeUrl() {
        return ApiResponse.ok(wechatAuthService.authorizeUrl());
    }

    @GetMapping("/wechat/callback")
    public ResponseEntity<Void> wechatCallback(@RequestParam(required = false) String code,
                                               @RequestParam(required = false) String state) {
        String redirectUrl = wechatAuthService.handleCallback(code, state);
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(redirectUrl)).build();
    }

    @PostMapping("/wechat/exchange")
    public ApiResponse<AuthResponse> wechatExchange(@Valid @RequestBody WechatExchangeRequest request) {
        return ApiResponse.ok(wechatAuthService.exchangeTicket(request.ticket()));
    }

    @PostMapping("/password/reset")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ApiResponse.ok();
    }
}
