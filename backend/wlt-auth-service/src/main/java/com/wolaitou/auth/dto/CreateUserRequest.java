package com.wolaitou.auth.dto;

public record CreateUserRequest(
        String username,
        String password,
        String email,
        String phone
) {
}
