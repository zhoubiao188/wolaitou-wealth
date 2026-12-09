package com.wolaitou.auth.client;

import com.wolaitou.auth.dto.CreateUserRequest;
import com.wolaitou.auth.dto.UpdatePasswordRequest;
import com.wolaitou.auth.dto.UserAccount;
import com.wolaitou.auth.dto.WechatUserRequest;
import com.wolaitou.common.api.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "wlt-user-service", path = "/internal/users")
public interface UserAccountClient {

    @GetMapping("/by-username/{username}")
    ApiResponse<UserAccount> byUsername(@PathVariable("username") String username);

    @GetMapping("/by-phone/{phone}")
    ApiResponse<UserAccount> byPhone(@PathVariable("phone") String phone);

    @GetMapping("/by-wechat/{openid}")
    ApiResponse<UserAccount> byWechat(@PathVariable("openid") String openid);

    @PostMapping("/wechat")
    ApiResponse<UserAccount> createWechat(@RequestBody WechatUserRequest request);

    @PostMapping
    ApiResponse<UserAccount> create(@RequestBody CreateUserRequest request);

    @PutMapping("/{id}/password")
    ApiResponse<Void> updatePassword(@PathVariable("id") Long id, @RequestBody UpdatePasswordRequest request);

    @PutMapping("/{id}/last-login")
    ApiResponse<Void> markLogin(@PathVariable("id") Long id);
}
