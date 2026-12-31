package com.wolaitou.order.service;

import com.wolaitou.order.domain.OrderStatus;
import com.wolaitou.order.dto.OrderStats;
import com.wolaitou.order.dto.OrderSummary;
import com.wolaitou.order.dto.OrderView;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.properties.hibernate.generate_statistics=true",
        "logging.level.org.hibernate.engine.internal.StatisticalLoggingSessionEventListener=OFF"
})
@Import({OrderStatisticsService.class, OrderMapper.class})
class OrderStatisticsServiceTest {

    @Autowired OrderStatisticsService service;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManagerFactory entityManagerFactory;

    private final LocalDate today = LocalDate.now(ZoneId.of("Asia/Shanghai"));

    @Test
    void summaryCountsOnlyThisUsersPaidPrincipalAndInterest() {
        LocalDateTime now = today.atTime(12, 0);
        insert(1, 1, OrderStatus.PENDING_PAYMENT, "10.00", now);
        insert(2, 1, OrderStatus.PAID, "20.01", now);
        insert(3, 1, OrderStatus.EARNING, "30.02", now);
        insert(4, 1, OrderStatus.COMPLETED, "40.03", now);
        insert(5, 1, OrderStatus.CANCELLED, "50.00", now);
        insert(6, 2, OrderStatus.PAID, "60.00", now);

        Statistics sql = resetStatistics();
        assertThat(service.summary(1L)).isEqualTo(new OrderSummary(
                new BigDecimal("90.06"), new BigDecimal("0.33"), 5, 1, 2, 1));
        assertThat(sql.getPrepareStatementCount()).isOne();
        assertThat(service.summary(3L)).isEqualTo(new OrderSummary(
                BigDecimal.ZERO, BigDecimal.ZERO, 0, 0, 0, 0));
    }

    @Test
    void dashboardGroupsAllOrdersByCreationDayAndExcludesTomorrowFromToday() {
        insert(1, 1, OrderStatus.PAID, "10.00", today.minusDays(7).atTime(23, 59));
        insert(2, 2, OrderStatus.COMPLETED, "20.00", today.minusDays(6).atStartOfDay());
        insert(3, 1, OrderStatus.PENDING_PAYMENT, "30.01", today.atStartOfDay());
        insert(4, 2, OrderStatus.CANCELLED, "40.02", today.atTime(23, 59, 59, 999999000));
        insert(5, 2, OrderStatus.PAID, "50.00", today.plusDays(1).atStartOfDay());

        Statistics sql = resetStatistics();
        OrderStats stats = service.stats();
        assertThat(sql.getPrepareStatementCount()).isEqualTo(2);
        assertThat(sql.getEntityLoadCount()).isZero();
        assertThat(stats.totalOrders()).isEqualTo(5);
        assertThat(stats.paidOrders()).isEqualTo(3);
        assertThat(stats.totalInvestment()).isEqualByComparingTo("80.00");
        assertThat(stats.statusCounts()).extracting(OrderStats.StatusCount::count)
                .containsExactly(1L, 2L, 0L, 1L, 1L);
        assertThat(stats.todayOrders()).isEqualTo(2);
        assertThat(stats.todayInvestment()).isEqualByComparingTo("70.03");
        assertThat(stats.dailyTrend()).hasSize(7);
        assertThat(stats.dailyTrend().get(0)).isEqualTo(new OrderStats.DailyTrend(
                today.minusDays(6).toString(), 1, new BigDecimal("20.00")));
        assertThat(stats.dailyTrend().get(1)).isEqualTo(new OrderStats.DailyTrend(
                today.minusDays(5).toString(), 0, BigDecimal.ZERO));
        assertThat(stats.dailyTrend().get(6)).isEqualTo(new OrderStats.DailyTrend(
                today.toString(), stats.todayOrders(), stats.todayInvestment()));
    }

    @Test
    void recentLimitsRowsInDatabaseAndBreaksTiesById() {
        for (int i = 1; i <= 21; i++) {
            insert(i, 1, OrderStatus.PAID, "1.00", today.atStartOfDay());
        }
        Statistics sql = resetStatistics();
        assertThat(service.recent(2)).extracting(OrderView::orderNo).containsExactly("O21", "O20");
        assertThat(sql.getEntityLoadCount()).isEqualTo(2);
        assertThat(service.recent(0)).hasSize(1);
        assertThat(service.recent(21)).hasSize(20);
    }

    private Statistics resetStatistics() {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        return statistics;
    }

    private void insert(int number, long userId, OrderStatus status, String amount, LocalDateTime createdAt) {
        jdbc.update("""
                insert into orders (order_no, user_id, username, product_id, product_name, bank,
                    amount, annual_rate, term_days, expected_interest, status, version, created_at, updated_at)
                values (?, ?, 'user', 1, 'product', 'bank', ?, 3, 30, 0.11, ?, 0, ?, ?)
                """, "O" + number, userId, new BigDecimal(amount), status.name(), createdAt, createdAt);
    }
}
