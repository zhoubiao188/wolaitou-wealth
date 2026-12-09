package com.wolaitou.user.controller;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.common.api.PageResponse;
import com.wolaitou.user.dto.UpdateRoleRequest;
import com.wolaitou.user.dto.UpdateStatusRequest;
import com.wolaitou.user.dto.UserProfile;
import com.wolaitou.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public ApiResponse<PageResponse<UserProfile>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(userService.search(keyword, status, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<UserProfile> detail(@PathVariable Long id) {
        return ApiResponse.ok(userService.getProfile(id));
    }

    @PutMapping("/{id}/status")
    public ApiResponse<UserProfile> updateStatus(@PathVariable Long id,
                                                 @Valid @RequestBody UpdateStatusRequest request) {
        return ApiResponse.ok(userService.updateStatus(id, request.status()));
    }

    @PutMapping("/{id}/role")
    public ApiResponse<UserProfile> updateRole(@PathVariable Long id,
                                               @Valid @RequestBody UpdateRoleRequest request) {
        return ApiResponse.ok(userService.updateRole(id, request.role()));
    }
}
