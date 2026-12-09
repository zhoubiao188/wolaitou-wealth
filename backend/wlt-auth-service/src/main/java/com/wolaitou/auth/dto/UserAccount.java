package com.wolaitou.auth.dto;

import java.time.LocalDateTime;
import java.util.List;

public record UserAccount(
        Long id,
        String username,
        String password,
        String email,
        String phone,
        Integer status,
        String avatar,
        List<String> roles,
        LocalDateTime createdAt
) {
}
