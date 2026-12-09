package com.wolaitou.order.dto;

import java.math.BigDecimal;
import java.util.List;

public record OrderStats(
        long totalOrders,
        long paidOrders,
        BigDecimal totalInvestment,
        long todayOrders,
        BigDecimal todayInvestment,
        List<StatusCount> statusCounts,
        List<DailyTrend> dailyTrend
) {
    public record StatusCount(String status, long count) {
    }

    public record DailyTrend(String date, long orders, BigDecimal investment) {
    }
}
