package com.wolaitou.order.controller;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.common.api.PageResponse;
import com.wolaitou.common.security.SecurityUtils;
import com.wolaitou.order.dto.PaymentView;
import com.wolaitou.order.dto.RechargeRequest;
import com.wolaitou.order.dto.RechargeView;
import com.wolaitou.order.service.RechargeService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final RechargeService rechargeService;

    public WalletController(RechargeService rechargeService) {
        this.rechargeService = rechargeService;
    }

    @PostMapping("/recharges")
    public ApiResponse<PaymentView> createRecharge(@AuthenticationPrincipal Jwt jwt,
                                                   @Valid @RequestBody RechargeRequest request) {
        return ApiResponse.ok(rechargeService.create(SecurityUtils.userId(jwt), request.amount()));
    }

    @GetMapping("/recharges")
    public ApiResponse<PageResponse<RechargeView>> list(@AuthenticationPrincipal Jwt jwt,
                                                        @RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(rechargeService.list(SecurityUtils.userId(jwt), page, size));
    }
}
