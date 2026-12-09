package com.wolaitou.user.controller;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.common.security.SecurityUtils;
import com.wolaitou.user.dto.ChangePasswordRequest;
import com.wolaitou.user.dto.UpdateProfileRequest;
import com.wolaitou.user.dto.UserProfile;
import com.wolaitou.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public ApiResponse<UserProfile> me(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(userService.getProfile(SecurityUtils.userId(jwt)));
    }

    @PutMapping("/me")
    public ApiResponse<UserProfile> updateProfile(@AuthenticationPrincipal Jwt jwt,
                                                   @Valid @RequestBody UpdateProfileRequest request) {
        return ApiResponse.ok(userService.updateProfile(SecurityUtils.userId(jwt), request));
    }

    @PutMapping("/me/password")
    public ApiResponse<Void> changePassword(@AuthenticationPrincipal Jwt jwt,
                                            @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(SecurityUtils.userId(jwt), request);
        return ApiResponse.ok();
    }
}
