package com.wolaitou.user.dto;

public record UserStats(
        long totalUsers,
        long activeUsers,
        long frozenUsers,
        long newUsersToday
) {
}
