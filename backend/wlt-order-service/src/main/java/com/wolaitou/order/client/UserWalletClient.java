package com.wolaitou.order.client;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.order.dto.WalletAccountView;
import com.wolaitou.order.dto.WalletBalanceResult;
import com.wolaitou.order.dto.WalletCreditRequest;
import com.wolaitou.order.dto.WalletCreditResult;
import com.wolaitou.order.dto.WalletHoldRequest;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "wlt-user-service", path = "/internal/users")
public interface UserWalletClient {

    @PostMapping("/{id}/wallet/credit")
    ApiResponse<WalletCreditResult> credit(@PathVariable("id") Long id,
                                           @RequestBody WalletCreditRequest request);

    @GetMapping("/{id}/wallet-account")
    ApiResponse<WalletAccountView> walletAccount(@PathVariable("id") Long id);

    @PostMapping("/{id}/wallet/freeze")
    ApiResponse<WalletBalanceResult> freeze(@PathVariable("id") Long id,
                                            @RequestBody WalletHoldRequest request);

    @PostMapping("/{id}/wallet/release")
    ApiResponse<WalletBalanceResult> release(@PathVariable("id") Long id,
                                             @RequestBody WalletHoldRequest request);

    @PostMapping("/{id}/wallet/settle")
    ApiResponse<WalletBalanceResult> settle(@PathVariable("id") Long id,
                                            @RequestBody WalletHoldRequest request);
}
