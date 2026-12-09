package com.wolaitou.user.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateRoleRequest(
        @NotBlank(message = "角色不能为空")
        String role
) {
}
