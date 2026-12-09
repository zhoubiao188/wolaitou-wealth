package com.wolaitou.order.controller;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.common.api.PageResponse;
import com.wolaitou.common.security.SecurityUtils;
import com.wolaitou.order.dto.PaymentView;
import com.wolaitou.order.dto.RechargeRequest;
import com.wolaitou.order.dto.RechargeView;
import com.wolaitou.order.dto.WithdrawalRequest;
import com.wolaitou.order.dto.WithdrawalView;
import com.wolaitou.order.service.RechargeService;
import com.wolaitou.order.service.WithdrawalService;
import com.wolaitou.order.service.WithdrawalTransferService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final RechargeService rechargeService;
    private final WithdrawalService withdrawalService;
    private final WithdrawalTransferService withdrawalTransferService;

    public WalletController(RechargeService rechargeService,
                            WithdrawalService withdrawalService,
                            WithdrawalTransferService withdrawalTransferService) {
        this.rechargeService = rechargeService;
        this.withdrawalService = withdrawalService;
        this.withdrawalTransferService = withdrawalTransferService;
    }

    @PostMapping("/recharges")
    public ApiResponse<PaymentView> createRecharge(@AuthenticationPrincipal Jwt jwt,
                                                   @Valid @RequestBody RechargeRequest request) {
        return ApiResponse.ok(rechargeService.create(SecurityUtils.userId(jwt), request.amount(), request.channel()));
    }

    @GetMapping("/recharges")
    public ApiResponse<PageResponse<RechargeView>> list(@AuthenticationPrincipal Jwt jwt,
                                                        @RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(rechargeService.list(SecurityUtils.userId(jwt), page, size));
    }

    @PostMapping("/withdrawals")
    public ApiResponse<WithdrawalView> createWithdrawal(@AuthenticationPrincipal Jwt jwt,
                                                        @Valid @RequestBody WithdrawalRequest request) {
        return ApiResponse.ok(withdrawalService.create(
                SecurityUtils.userId(jwt),
                SecurityUtils.username(jwt),
                request
        ));
    }

    @GetMapping("/withdrawals")
    public ApiResponse<PageResponse<WithdrawalView>> listWithdrawals(@AuthenticationPrincipal Jwt jwt,
                                                                     @RequestParam(defaultValue = "1") int page,
                                                                     @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(withdrawalService.list(SecurityUtils.userId(jwt), page, size));
    }

    @GetMapping("/withdrawals/{withdrawalNo}")
    public ApiResponse<WithdrawalView> withdrawalDetail(@AuthenticationPrincipal Jwt jwt,
                                                        @PathVariable String withdrawalNo) {
        return ApiResponse.ok(withdrawalService.detail(SecurityUtils.userId(jwt), withdrawalNo));
    }

    @PostMapping("/withdrawals/{withdrawalNo}/cancel")
    public ApiResponse<WithdrawalView> cancelWithdrawal(@AuthenticationPrincipal Jwt jwt,
                                                        @PathVariable String withdrawalNo) {
        return ApiResponse.ok(withdrawalService.cancel(SecurityUtils.userId(jwt), withdrawalNo));
    }

    @PostMapping("/withdrawals/{withdrawalNo}/sync")
    public ApiResponse<WithdrawalView> syncWithdrawal(@AuthenticationPrincipal Jwt jwt,
                                                      @PathVariable String withdrawalNo) {
        Long userId = SecurityUtils.userId(jwt);
        withdrawalTransferService.syncForUser(userId, withdrawalNo);
        return ApiResponse.ok(withdrawalService.detail(userId, withdrawalNo));
    }
}
