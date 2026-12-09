package com.wolaitou.order.controller;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.common.api.PageResponse;
import com.wolaitou.common.security.SecurityUtils;
import com.wolaitou.order.dto.AdminWithdrawalView;
import com.wolaitou.order.dto.WithdrawalReviewRequest;
import com.wolaitou.order.service.WithdrawalService;
import com.wolaitou.order.service.WithdrawalTransferService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/withdrawals")
@PreAuthorize("hasRole('ADMIN')")
public class AdminWithdrawalController {

    private final WithdrawalService withdrawalService;
    private final WithdrawalTransferService withdrawalTransferService;

    public AdminWithdrawalController(WithdrawalService withdrawalService,
                                     WithdrawalTransferService withdrawalTransferService) {
        this.withdrawalService = withdrawalService;
        this.withdrawalTransferService = withdrawalTransferService;
    }

    @GetMapping
    public ApiResponse<PageResponse<AdminWithdrawalView>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String channel,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(withdrawalService.adminSearch(keyword, status, channel, page, size));
    }

    @GetMapping("/{withdrawalNo}")
    public ApiResponse<AdminWithdrawalView> detail(@PathVariable String withdrawalNo) {
        return ApiResponse.ok(withdrawalService.adminDetail(withdrawalNo));
    }

    @PostMapping("/{withdrawalNo}/approve")
    public ApiResponse<AdminWithdrawalView> approve(@AuthenticationPrincipal Jwt jwt,
                                                    @PathVariable String withdrawalNo,
                                                    @Valid @RequestBody(required = false) WithdrawalReviewRequest request) {
        return ApiResponse.ok(withdrawalService.approve(
                withdrawalNo,
                SecurityUtils.userId(jwt),
                SecurityUtils.username(jwt),
                request == null ? null : request.remark()
        ));
    }

    @PostMapping("/{withdrawalNo}/reject")
    public ApiResponse<AdminWithdrawalView> reject(@AuthenticationPrincipal Jwt jwt,
                                                   @PathVariable String withdrawalNo,
                                                   @Valid @RequestBody WithdrawalReviewRequest request) {
        return ApiResponse.ok(withdrawalService.reject(
                withdrawalNo,
                SecurityUtils.userId(jwt),
                SecurityUtils.username(jwt),
                request.remark()
        ));
    }

    @PostMapping("/{withdrawalNo}/sync")
    public ApiResponse<AdminWithdrawalView> sync(@PathVariable String withdrawalNo) {
        withdrawalTransferService.syncOne(withdrawalNo);
        return ApiResponse.ok(withdrawalService.adminDetail(withdrawalNo));
    }
}
