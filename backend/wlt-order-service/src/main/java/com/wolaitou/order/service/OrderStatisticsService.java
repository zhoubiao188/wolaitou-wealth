package com.wolaitou.order.service;

import com.wolaitou.order.domain.OrderStatus;
import com.wolaitou.order.dto.OrderStats;
import com.wolaitou.order.dto.OrderSummary;
import com.wolaitou.order.dto.OrderView;
import com.wolaitou.order.repository.OrderRepository;
import com.wolaitou.order.repository.OrderRepository.DailyTotals;
import com.wolaitou.order.repository.OrderRepository.StatusTotals;
import com.wolaitou.order.repository.OrderRepository.UserStatusTotals;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class OrderStatisticsService {

    private static final Set<OrderStatus> PAID_STATUSES =
            EnumSet.of(OrderStatus.PAID, OrderStatus.EARNING, OrderStatus.COMPLETED);

    private final OrderRepository orders;
    private final OrderMapper mapper;
    private final ZoneId databaseZone;

    public OrderStatisticsService(OrderRepository orders, OrderMapper mapper,
                                  @Value("${spring.jpa.properties.hibernate.jdbc.time_zone}") ZoneId databaseZone) {
        this.orders = orders;
        this.mapper = mapper;
        this.databaseZone = databaseZone;
    }

    public OrderSummary summary(Long userId) {
        List<UserStatusTotals> totals = orders.totalsByStatusForUser(userId);
        Map<OrderStatus, Long> counts = countsByStatus(totals);
        BigDecimal interest = totals.stream()
                .filter(row -> PAID_STATUSES.contains(row.getStatus()))
                .map(UserStatusTotals::getInterest)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new OrderSummary(totalInvestment(totals), interest, totalOrders(totals),
                counts.getOrDefault(OrderStatus.PENDING_PAYMENT, 0L),
                counts.getOrDefault(OrderStatus.PAID, 0L) + counts.getOrDefault(OrderStatus.EARNING, 0L),
                counts.getOrDefault(OrderStatus.COMPLETED, 0L));
    }

    public OrderStats stats() {
        LocalDate today = LocalDate.now(databaseZone);
        List<StatusTotals> totals = orders.totalsByStatus();
        Map<OrderStatus, Long> counts = countsByStatus(totals);
        long paid = PAID_STATUSES.stream().mapToLong(status -> counts.getOrDefault(status, 0L)).sum();
        List<OrderStats.StatusCount> distribution = Arrays.stream(OrderStatus.values())
                .map(status -> new OrderStats.StatusCount(status.name(), counts.getOrDefault(status, 0L)))
                .toList();

        List<OrderStats.DailyTrend> trend = dailyTrend(today);
        OrderStats.DailyTrend current = trend.get(trend.size() - 1);
        return new OrderStats(totalOrders(totals), paid, totalInvestment(totals),
                current.orders(), current.investment(), distribution, trend);
    }

    private Map<OrderStatus, Long> countsByStatus(List<? extends StatusTotals> totals) {
        return totals.stream().collect(Collectors.toMap(StatusTotals::getStatus, StatusTotals::getOrders));
    }

    private long totalOrders(List<? extends StatusTotals> totals) {
        return totals.stream().mapToLong(StatusTotals::getOrders).sum();
    }

    private BigDecimal totalInvestment(List<? extends StatusTotals> totals) {
        return totals.stream()
                .filter(row -> PAID_STATUSES.contains(row.getStatus()))
                .map(StatusTotals::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // 趋势按创建日统计所有订单，包括待支付和已取消订单。
    private List<OrderStats.DailyTrend> dailyTrend(LocalDate today) {
        LocalDate start = today.minusDays(6);
        LocalDate end = today.plusDays(1);
        Map<LocalDate, OrderStats.DailyTrend> byDate = new HashMap<>();
        for (DailyTotals row : orders.dailyTotals(start, end)) {
            LocalDate date = row.getOrderDate();
            byDate.put(date, new OrderStats.DailyTrend(date.toString(), row.getOrders(), row.getAmount()));
        }
        return start.datesUntil(end)
                .map(date -> byDate.getOrDefault(date, new OrderStats.DailyTrend(date.toString(), 0, BigDecimal.ZERO)))
                .toList();
    }

    public List<OrderView> recent(int limit) {
        int size = Math.min(Math.max(limit, 1), 20);
        return orders.findByOrderByCreatedAtDescIdDesc(PageRequest.of(0, size))
                .stream().map(mapper::toView).toList();
    }
}
