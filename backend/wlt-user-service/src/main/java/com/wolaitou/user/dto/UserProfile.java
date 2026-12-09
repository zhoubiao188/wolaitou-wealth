package com.wolaitou.user.dto;

import java.time.LocalDateTime;
import java.util.List;

public record UserProfile(
        Long id,
        String username,
        String email,
        String phone,
        String avatar,
        java.math.BigDecimal balance,
        Integer status,
        List<String> roles,
        LocalDateTime createdAt,
        LocalDateTime lastLoginAt
) {
}
