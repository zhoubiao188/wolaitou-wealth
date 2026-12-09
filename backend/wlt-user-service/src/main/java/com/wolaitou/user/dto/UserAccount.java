package com.wolaitou.user.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 仅用于服务间调用的账户快照，包含密码哈希。
 */
public record UserAccount(
        Long id,
        String username,
        String password,
        String email,
        String phone,
        Integer status,
        String avatar,
        java.math.BigDecimal balance,
        List<String> roles,
        LocalDateTime createdAt
) {
}
