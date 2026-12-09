package com.wolaitou.auth.dto;

import java.util.List;

public record AuthUser(
        Long id,
        String username,
        String email,
        String phone,
        String avatar,
        List<String> roles
) {
}
