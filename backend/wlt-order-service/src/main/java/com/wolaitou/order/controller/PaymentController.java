package com.wolaitou.order.controller;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.common.security.SecurityUtils;
import com.wolaitou.order.dto.PaymentView;
import com.wolaitou.order.service.PaymentService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping("/{paymentNo}")
    public ApiResponse<PaymentView> detail(@AuthenticationPrincipal Jwt jwt, @PathVariable String paymentNo) {
        return ApiResponse.ok(paymentService.getPayment(SecurityUtils.userId(jwt), paymentNo));
    }

    @PostMapping("/{paymentNo}/sync")
    public ApiResponse<PaymentView> sync(@AuthenticationPrincipal Jwt jwt, @PathVariable String paymentNo) {
        return ApiResponse.ok(paymentService.syncPayment(SecurityUtils.userId(jwt), paymentNo));
    }

    @PostMapping("/{paymentNo}/mock-confirm")
    public ApiResponse<PaymentView> mockConfirm(@AuthenticationPrincipal Jwt jwt, @PathVariable String paymentNo) {
        return ApiResponse.ok(paymentService.mockConfirm(SecurityUtils.userId(jwt), paymentNo));
    }
}
