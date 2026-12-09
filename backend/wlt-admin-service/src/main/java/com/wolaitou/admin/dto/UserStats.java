package com.wolaitou.admin.dto;

public record UserStats(
        long totalUsers,
        long activeUsers,
        long frozenUsers,
        long newUsersToday
) {
}
