package com.wolaitou.admin.dto;

import java.math.BigDecimal;
import java.util.List;

public record DashboardOverview(
        long totalUsers,
        long activeUsers,
        long newUsersToday,
        long totalProducts,
        long onSaleProducts,
        long totalOrders,
        long paidOrders,
        BigDecimal totalInvestment,
        long todayOrders,
        BigDecimal todayInvestment,
        List<OrderStatsView.StatusCount> orderStatusDistribution,
        List<OrderStatsView.DailyTrend> dailyTrend,
        List<RecentOrderView> recentOrders,
        List<TopProductView> topProducts
) {
}
