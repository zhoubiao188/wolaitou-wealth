package com.wolaitou.admin.service;

import com.wolaitou.admin.client.OrderStatsClient;
import com.wolaitou.admin.client.ProductStatsClient;
import com.wolaitou.admin.client.UserStatsClient;
import com.wolaitou.admin.dto.DashboardOverview;
import com.wolaitou.admin.dto.OrderStatsView;
import com.wolaitou.admin.dto.ProductStats;
import com.wolaitou.admin.dto.RecentOrderView;
import com.wolaitou.admin.dto.TopProductView;
import com.wolaitou.admin.dto.UserStats;
import com.wolaitou.common.api.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Supplier;

@Service
public class DashboardService {

    private static final Logger log = LoggerFactory.getLogger(DashboardService.class);

    private final UserStatsClient userStatsClient;
    private final ProductStatsClient productStatsClient;
    private final OrderStatsClient orderStatsClient;

    public DashboardService(UserStatsClient userStatsClient,
                            ProductStatsClient productStatsClient,
                            OrderStatsClient orderStatsClient) {
        this.userStatsClient = userStatsClient;
        this.productStatsClient = productStatsClient;
        this.orderStatsClient = orderStatsClient;
    }

    public DashboardOverview overview() {
        UserStats users = safe(() -> unwrap(userStatsClient.stats()),
                new UserStats(0, 0, 0, 0), "用户统计");
        ProductStats products = safe(() -> unwrap(productStatsClient.stats()),
                new ProductStats(0, 0, 0, 0), "产品统计");
        OrderStatsView orders = safe(() -> unwrap(orderStatsClient.stats()),
                new OrderStatsView(0, 0, BigDecimal.ZERO, 0, BigDecimal.ZERO, List.of(), List.of()), "订单统计");
        List<RecentOrderView> recent = safe(() -> unwrap(orderStatsClient.recent(6)),
                List.of(), "最近订单");
        List<TopProductView> top = safe(() -> unwrap(productStatsClient.top(5)),
                List.of(), "热门产品");

        return new DashboardOverview(
                users.totalUsers(),
                users.activeUsers(),
                users.newUsersToday(),
                products.totalProducts(),
                products.onSaleProducts(),
                orders.totalOrders(),
                orders.paidOrders(),
                orders.totalInvestment(),
                orders.todayOrders(),
                orders.todayInvestment(),
                orders.statusCounts(),
                orders.dailyTrend(),
                recent,
                top
        );
    }

    private <T> T safe(Supplier<T> supplier, T fallback, String label) {
        try {
            return supplier.get();
        } catch (Exception ex) {
            log.warn("{} 聚合失败: {}", label, ex.getMessage());
            return fallback;
        }
    }

    private <T> T unwrap(ApiResponse<T> response) {
        if (response == null || response.data() == null) {
            throw new IllegalStateException("聚合服务返回空数据");
        }
        return response.data();
    }
}
