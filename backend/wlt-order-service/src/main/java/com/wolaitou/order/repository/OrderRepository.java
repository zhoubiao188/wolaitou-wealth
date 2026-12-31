package com.wolaitou.order.repository;

import com.wolaitou.order.domain.Order;
import com.wolaitou.order.domain.OrderStatus;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    Optional<Order> findByOrderNo(String orderNo);

    Optional<Order> findByOrderNoAndUserId(String orderNo, Long userId);

    boolean existsByOrderNo(String orderNo);

    List<Order> findByOrderByCreatedAtDescIdDesc(Pageable pageable);

    List<Order> findByStatusAndInterestStartAtLessThanEqual(OrderStatus status, LocalDateTime time);

    List<Order> findByStatusAndMaturityAtLessThanEqual(OrderStatus status, LocalDateTime time);

    List<Order> findByStatusAndCreatedAtBefore(OrderStatus status, LocalDateTime time);

    interface StatusTotals {
        OrderStatus getStatus();
        long getOrders();
        BigDecimal getAmount();
    }

    interface UserStatusTotals extends StatusTotals {
        BigDecimal getInterest();
    }

    interface DailyTotals {
        LocalDate getOrderDate();
        long getOrders();
        BigDecimal getAmount();
    }

    @Query("""
            select o.status as status, count(o) as orders, sum(o.amount) as amount
            from Order o group by o.status
            """)
    List<StatusTotals> totalsByStatus();

    @Query("""
            select o.status as status, count(o) as orders, sum(o.amount) as amount,
                   sum(o.expectedInterest) as interest
            from Order o where o.userId = :userId group by o.status
            """)
    List<UserStatusTotals> totalsByStatusForUser(@Param("userId") Long userId);

    // 按数据库自然日划分区间，避免 JVM 默认时区改变午夜边界。
    @Query("""
            select cast(o.createdAt as LocalDate) as orderDate, count(o) as orders, sum(o.amount) as amount
            from Order o
            where o.createdAt >= cast(:start as LocalDateTime) and o.createdAt < cast(:end as LocalDateTime)
            group by cast(o.createdAt as LocalDate)
            """)
    List<DailyTotals> dailyTotals(@Param("start") LocalDate start, @Param("end") LocalDate end);
}
