package com.wolaitou.order.client;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.order.dto.WalletCreditRequest;
import com.wolaitou.order.dto.WalletCreditResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "wlt-user-service", path = "/internal/users")
public interface UserWalletClient {

    @PostMapping("/{id}/wallet/credit")
    ApiResponse<WalletCreditResult> credit(@PathVariable("id") Long id,
                                           @RequestBody WalletCreditRequest request);
}
