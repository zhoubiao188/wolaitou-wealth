package com.wolaitou.user.controller;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.user.dto.CreateUserRequest;
import com.wolaitou.user.dto.UpdatePasswordRequest;
import com.wolaitou.user.dto.UserAccount;
import com.wolaitou.user.dto.UserStats;
import com.wolaitou.user.dto.WalletAccountView;
import com.wolaitou.user.dto.WalletBalanceResult;
import com.wolaitou.user.dto.WalletCreditRequest;
import com.wolaitou.user.dto.WalletCreditResult;
import com.wolaitou.user.dto.WalletHoldRequest;
import com.wolaitou.user.dto.WechatUserRequest;
import com.wolaitou.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/**
 * 仅供其他微服务调用的内部接口，由 X-Internal-Key 保护，网关不暴露。
 */
@RestController
@RequestMapping("/internal/users")
public class InternalUserController {

    private final UserService userService;

    public InternalUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/by-username/{username}")
    public ApiResponse<UserAccount> byUsername(@PathVariable String username) {
        return ApiResponse.ok(userService.findAccountByUsername(username));
    }

    @GetMapping("/by-phone/{phone}")
    public ApiResponse<UserAccount> byPhone(@PathVariable String phone) {
        return ApiResponse.ok(userService.findAccountByPhone(phone));
    }

    @PostMapping
    public ApiResponse<UserAccount> create(@Valid @RequestBody CreateUserRequest request) {
        return ApiResponse.ok(userService.createUser(request));
    }

    @PutMapping("/{id}/password")
    public ApiResponse<Void> updatePassword(@PathVariable Long id,
                                            @Valid @RequestBody UpdatePasswordRequest request) {
        userService.updatePassword(id, request.password());
        return ApiResponse.ok();
    }

    @PutMapping("/{id}/last-login")
    public ApiResponse<Void> markLogin(@PathVariable Long id) {
        userService.markLogin(id);
        return ApiResponse.ok();
    }

    @GetMapping("/by-wechat/{openid}")
    public ApiResponse<UserAccount> byWechat(@PathVariable String openid) {
        return ApiResponse.ok(userService.findAccountByWechatOpenid(openid));
    }

    @PostMapping("/wechat")
    public ApiResponse<UserAccount> createWechat(@RequestBody WechatUserRequest request) {
        return ApiResponse.ok(userService.createWechatUser(request));
    }

    @PostMapping("/{id}/wallet/credit")
    public ApiResponse<WalletCreditResult> creditWallet(@PathVariable Long id,
                                                        @Valid @RequestBody WalletCreditRequest request) {
        return ApiResponse.ok(userService.creditWallet(id, request));
    }

    @GetMapping("/{id}/wallet-account")
    public ApiResponse<WalletAccountView> walletAccount(@PathVariable Long id) {
        return ApiResponse.ok(userService.getWalletAccount(id));
    }

    @PostMapping("/{id}/wallet/freeze")
    public ApiResponse<WalletBalanceResult> freezeWallet(@PathVariable Long id,
                                                         @Valid @RequestBody WalletHoldRequest request) {
        return ApiResponse.ok(userService.freezeWallet(id, request));
    }

    @PostMapping("/{id}/wallet/release")
    public ApiResponse<WalletBalanceResult> releaseWallet(@PathVariable Long id,
                                                          @Valid @RequestBody WalletHoldRequest request) {
        return ApiResponse.ok(userService.releaseWallet(id, request));
    }

    @PostMapping("/{id}/wallet/settle")
    public ApiResponse<WalletBalanceResult> settleWallet(@PathVariable Long id,
                                                         @Valid @RequestBody WalletHoldRequest request) {
        return ApiResponse.ok(userService.settleWallet(id, request));
    }

    @GetMapping("/stats")
    public ApiResponse<UserStats> stats() {
        return ApiResponse.ok(userService.stats());
    }
}
